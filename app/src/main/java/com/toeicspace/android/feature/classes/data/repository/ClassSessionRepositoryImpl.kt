package com.toeicspace.android.feature.classes.data.repository

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.core.network.safeApiCall
import com.toeicspace.android.feature.classes.data.remote.ClassroomApiService
import com.toeicspace.android.feature.classes.data.remote.toDomain
import com.toeicspace.android.feature.classes.data.remote.toDomainOrNull
import com.toeicspace.android.feature.classes.domain.AttendanceRecord
import com.toeicspace.android.feature.classes.domain.ClassSession
import com.toeicspace.android.feature.classes.domain.ClassSessionRepository
import com.toeicspace.android.feature.classes.domain.InstantMeeting
import com.toeicspace.android.feature.classes.domain.MeetStatus
import com.toeicspace.android.feature.classes.domain.ScheduleConflict
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration

/** The last sessions and attendance loaded, and the account they belong to. */
private data class SessionCache(
    val userId: String,
    val sessions: Map<String, List<ClassSession>> = emptyMap(),
    val attendance: List<AttendanceRecord>? = null,
)

/**
 * Reads sessions, Meet rooms, attendance and conflicts from Classroom. Sessions are read 100 a page
 * (the API's maximum) until all are in; [MAX_PAGES] only guards against a misbehaving server.
 * Meet status and links are never cached: they change with the clock and the teacher's account.
 */
@Singleton
internal class ClassSessionRepositoryImpl
    @Inject
    constructor(
        private val classroomApiService: ClassroomApiService,
        private val sessionRepository: SessionRepository,
        private val json: Json,
    ) : ClassSessionRepository {
        private val mutex = Mutex()
        private var cache: SessionCache? = null

        /** Each load, all its pages included, gives up after this long; tests shorten it. */
        internal var loadTimeout: Duration = CLASS_LOAD_TIMEOUT

        override suspend fun getSessions(
            classId: String,
            from: Instant,
            to: Instant,
        ): AppResult<List<ClassSession>> =
            withLoadTimeout(loadTimeout) { readSessions(classId, from, to) }

        private suspend fun readSessions(
            classId: String,
            from: Instant,
            to: Instant,
        ): AppResult<List<ClassSession>> {
            // Whole seconds keep the query short: "2026-09-01T00:00:00Z".
            val fromParam = from.truncatedTo(ChronoUnit.SECONDS).toString()
            val toParam = to.truncatedTo(ChronoUnit.SECONDS).toString()
            val sessions = mutableListOf<ClassSession>()
            var page = 1
            var done = false
            while (!done) {
                val result =
                    safeApiCall(json) {
                        classroomApiService.getSessions(
                            classId,
                            fromParam,
                            toParam,
                            page,
                            PAGE_SIZE,
                        )
                    }
                if (result is AppResult.Failure) return result
                val dto = (result as AppResult.Success).data
                sessions += dto.items.mapNotNull { it.toDomainOrNull() }
                done = dto.items.isEmpty() ||
                    page * dto.pageSize >= dto.totalCount ||
                    page >= MAX_PAGES
                page++
            }
            val list = sessions.distinctBy { it.id }.sortedBy { it.startAt }
            updateCache { it.copy(sessions = it.sessions + (classId to list)) }
            return AppResult.Success(list)
        }

        override suspend fun cachedSessions(classId: String): List<ClassSession>? =
            currentCache()?.sessions?.get(classId)

        override suspend fun getMyAttendance(): AppResult<List<AttendanceRecord>> {
            val result =
                withLoadTimeout(loadTimeout) {
                    safeApiCall(json) { classroomApiService.getMyAttendance() }
                }.map { records ->
                    records
                        .mapNotNull { it.toDomainOrNull() }
                        .sortedByDescending { it.recordedAt ?: Instant.MIN }
                }
            if (result is AppResult.Success) updateCache { it.copy(attendance = result.data) }
            return result
        }

        override suspend fun cachedAttendance(): List<AttendanceRecord>? =
            currentCache()?.attendance

        override suspend fun getMeetStatus(sessionId: String): AppResult<MeetStatus> =
            withLoadTimeout(loadTimeout) {
                safeApiCall(json) { classroomApiService.getMeetStatus(sessionId) }
            }.map { it.toDomain() }

        override suspend fun getMeetLink(sessionId: String): AppResult<String> =
            when (
                val result =
                    withLoadTimeout(loadTimeout) {
                        safeApiCall(json) { classroomApiService.getMeetLink(sessionId) }
                    }
            ) {
                is AppResult.Failure -> result
                is AppResult.Success -> {
                    val url = result.data.url?.trim()
                    // Only a web link is opened; anything else is treated as no link at all.
                    if (url != null && url.startsWith("https://")) {
                        AppResult.Success(url)
                    } else {
                        AppResult.Failure(AppError.Unknown)
                    }
                }
            }

        override suspend fun getActiveInstantMeeting(classId: String): AppResult<InstantMeeting?> =
            withLoadTimeout(loadTimeout) {
                safeApiCall(json) {
                    val response = classroomApiService.getActiveInstantMeeting(classId)
                    if (!response.isSuccessful) throw HttpException(response)
                    response.body()?.toDomainOrNull()
                }
            }

        override suspend fun getScheduleConflicts(
            from: Instant,
            to: Instant,
        ): AppResult<List<ScheduleConflict>> =
            withLoadTimeout(loadTimeout) {
                safeApiCall(json) {
                    classroomApiService.getMyScheduleConflicts(
                        from = from.truncatedTo(ChronoUnit.SECONDS).toString(),
                        to = to.truncatedTo(ChronoUnit.SECONDS).toString(),
                        detailsPage = 1,
                        detailsPageSize = PAGE_SIZE,
                    )
                }
            }.map { preview ->
                preview.details
                    ?.items
                    .orEmpty()
                    .flatMap { it.toDomain() }
            }

        private suspend fun currentUserId(): String? =
            sessionRepository.session
                .filterIsInstance<SessionState.Ready>()
                .first()
                .user
                ?.id

        private suspend fun currentCache(): SessionCache? {
            val userId = currentUserId() ?: return null
            return mutex.withLock { cache?.takeIf { it.userId == userId } }
        }

        private suspend fun updateCache(transform: (SessionCache) -> SessionCache) {
            val userId = currentUserId() ?: return
            mutex.withLock {
                val current = cache?.takeIf { it.userId == userId } ?: SessionCache(userId)
                cache = transform(current)
            }
        }

        private companion object {
            const val PAGE_SIZE = 100
            const val MAX_PAGES = 10
        }
    }

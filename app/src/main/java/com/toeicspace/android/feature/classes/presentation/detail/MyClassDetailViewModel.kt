package com.toeicspace.android.feature.classes.presentation.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.Clock
import com.toeicspace.android.feature.classes.domain.AttendanceRecord
import com.toeicspace.android.feature.classes.domain.AttendanceStatus
import com.toeicspace.android.feature.classes.domain.AttendanceSummary
import com.toeicspace.android.feature.classes.domain.ClassSession
import com.toeicspace.android.feature.classes.domain.ClassSessionRepository
import com.toeicspace.android.feature.classes.domain.InstantMeeting
import com.toeicspace.android.feature.classes.domain.MeetStatus
import com.toeicspace.android.feature.classes.domain.ScheduleConflict
import com.toeicspace.android.feature.classes.domain.SessionStatus
import com.toeicspace.android.feature.classes.domain.StudentClass
import com.toeicspace.android.feature.classes.domain.StudentClassRepository
import com.toeicspace.android.feature.classes.domain.sessionWindow
import com.toeicspace.android.feature.classes.navigation.MyClassDetailDestination
import com.toeicspace.android.feature.classes.presentation.components.isNotFound
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

private const val HTTP_FORBIDDEN = 403

/** The same pace as the web page. */
private const val INSTANT_MEETING_POLL_MS = 30_000L

private val AppError?.isUnreachable: Boolean
    get() = this == AppError.Network || this == AppError.ServerUnreachable

private val AppError.isDenied: Boolean
    get() =
        this == AppError.Unauthorized ||
            isNotFound ||
            (this as? AppError.Server)?.status == HTTP_FORBIDDEN

/** The Meet room of the session the student opened. */
data class MeetUiState(
    val sessionId: String,
    val status: MeetStatus? = null,
    val isChecking: Boolean = true,
    val error: AppError? = null,
    val isJoining: Boolean = false,
    /** Asking for the link failed, typically because the room just closed (403). */
    val joinError: AppError? = null,
    /** The link came back but no app on the device could open it. */
    val cannotOpenLink: Boolean = false,
)

/** The meeting the teacher has open outside the schedule, if any. */
data class InstantMeetingUiState(
    val meeting: InstantMeeting? = null,
    val isChecking: Boolean = false,
    /** The last check failed; [meeting] is then what the one before found. */
    val error: AppError? = null,
    val cannotOpenLink: Boolean = false,
)

data class MyClassDetailUiState(
    val studentClass: StudentClass? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    // region Class sessions (SESSIONS): `now` is when the page last loaded, to split past and upcoming.
    val now: Instant = Instant.EPOCH,
    val sessions: List<ClassSession>? = null,
    val isSessionsLoading: Boolean = false,
    val sessionsError: AppError? = null,
    /** All of the student's records; only those of this class's sessions are shown. */
    val allAttendance: List<AttendanceRecord>? = null,
    val attendanceError: AppError? = null,
    val conflicts: List<ScheduleConflict> = emptyList(),
    val selectedSessionId: String? = null,
    val meet: MeetUiState? = null,
    val showAllPast: Boolean = false,
    val instantMeeting: InstantMeetingUiState = InstantMeetingUiState(),
    // endregion
) {
    /** Not enrolled any more, or the class was removed: there is nothing to retry. */
    val isNotFound: Boolean get() = error?.isNotFound == true

    val isStale: Boolean get() = studentClass != null && error != null && !isNotFound

    // region Class sessions (SESSIONS)
    val upcomingSessions: List<ClassSession>
        get() = sessions.orEmpty().filter { it.isUpcoming(now) }.sortedBy { it.startAt }

    /** Most recent first. */
    val pastSessions: List<ClassSession>
        get() =
            sessions
                .orEmpty()
                .filterNot {
                    it.isUpcoming(
                        now,
                    )
                }.sortedByDescending { it.startAt }

    /** The first session still to come that has not been cancelled; it is highlighted. */
    val nextSession: ClassSession?
        get() = upcomingSessions.firstOrNull { it.status != SessionStatus.CANCELLED }

    val attendanceBySession: Map<String, AttendanceRecord>
        get() {
            val ids = sessions.orEmpty().mapTo(HashSet()) { it.id }
            return allAttendance
                .orEmpty()
                .filter { it.sessionId in ids }
                .associateBy { it.sessionId }
        }

    val attendanceSummary: AttendanceSummary
        get() {
            val counts = attendanceBySession.values.groupingBy { it.status }.eachCount()
            return AttendanceSummary(
                present = counts[AttendanceStatus.PRESENT] ?: 0,
                late = counts[AttendanceStatus.LATE] ?: 0,
                absent = counts[AttendanceStatus.ABSENT] ?: 0,
                excused = counts[AttendanceStatus.EXCUSED] ?: 0,
            )
        }

    /** This class's own conflicts still to come, one per session. */
    val classConflicts: List<ScheduleConflict>
        get() =
            conflicts
                .filter { it.classId == studentClass?.id && it.overlapEnd.isAfter(now) }
                .distinctBy { it.sessionId }
                .sortedBy { it.overlapStart }
    // endregion
}

sealed interface MyClassDetailEvent {
    /** Open the Meet room in the browser or the Meet app. */
    data class OpenMeet(
        val url: String,
    ) : MyClassDetailEvent

    /** Open the room of the meeting going on outside the schedule. */
    data class OpenInstantMeeting(
        val url: String,
    ) : MyClassDetailEvent
}

@HiltViewModel
class MyClassDetailViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: StudentClassRepository,
        private val sessionRepository: ClassSessionRepository,
        private val clock: Clock,
    ) : ViewModel() {
        // Read by key, not toRoute(), so plain JVM tests can build the handle from a map.
        private val classId: String =
            checkNotNull(savedStateHandle[MyClassDetailDestination.ARG_CLASS_ID]) {
                "MyClassDetailDestination needs a classId"
            }

        private val _uiState = MutableStateFlow(MyClassDetailUiState(now = now()))
        val uiState: StateFlow<MyClassDetailUiState> = _uiState.asStateFlow()

        private val _events = Channel<MyClassDetailEvent>(Channel.BUFFERED)
        val events: Flow<MyClassDetailEvent> = _events.receiveAsFlow()

        private var meetJob: Job? = null
        private var instantMeetingJob: Job? = null

        init {
            viewModelScope.launch {
                // The row tapped in the list is already known, so the page opens with it filled in.
                repository.cachedClass(classId)?.let { cached ->
                    val cachedSessions = sessionRepository.cachedSessions(classId)
                    val cachedAttendance = sessionRepository.cachedAttendance()
                    _uiState.update {
                        it.copy(
                            studentClass = cached,
                            isLoading = false,
                            isRefreshing = true,
                            sessions = cachedSessions,
                            allAttendance = cachedAttendance,
                        )
                    }
                }
                fetch()
            }
        }

        fun onRefresh() {
            if (isBusy()) return
            _uiState.update { it.copy(isRefreshing = true) }
            onCheckInstantMeeting()
            viewModelScope.launch { fetch() }
        }

        fun onRetry() {
            if (isBusy()) return
            _uiState.update { state ->
                if (state.studentClass == null) {
                    state.copy(isLoading = true, error = null)
                } else {
                    state.copy(isRefreshing = true)
                }
            }
            onCheckInstantMeeting()
            viewModelScope.launch { fetch() }
        }

        // region Class sessions (SESSIONS)

        /** Retries only the sessions and attendance, from their own section. */
        fun onRetrySessions() {
            val state = _uiState.value
            val studentClass = state.studentClass ?: return
            if (isBusy() || state.isSessionsLoading) return
            _uiState.update { it.copy(isSessionsLoading = true, now = now()) }
            viewModelScope.launch {
                coroutineScope {
                    launch { loadAttendance() }
                    loadSessions(studentClass)
                }
            }
        }

        /** Opens a session's details, or closes them when it is already open. */
        fun onSessionClick(sessionId: String) {
            if (_uiState.value.selectedSessionId == sessionId) {
                meetJob?.cancel()
                _uiState.update { it.copy(selectedSessionId = null, meet = null) }
            } else {
                select(sessionId)
            }
        }

        fun onTogglePastSessions() {
            _uiState.update { it.copy(showAllPast = !it.showAllPast) }
        }

        /** Asks again whether the selected session's room is ready and open. */
        fun onCheckMeet() {
            val meet = _uiState.value.meet ?: return
            if (meet.isChecking || meet.isJoining) return
            _uiState.update { it.copy(now = now()) }
            checkMeet(meet.sessionId)
        }

        fun onJoinMeet() {
            val meet = _uiState.value.meet ?: return
            if (meet.isJoining || meet.isChecking || meet.status?.canJoin != true) return
            val sessionId = meet.sessionId
            updateMeet(sessionId) {
                it.copy(isJoining = true, joinError = null, cannotOpenLink = false)
            }
            viewModelScope.launch {
                when (val result = sessionRepository.getMeetLink(sessionId)) {
                    is AppResult.Success -> {
                        updateMeet(sessionId) { it.copy(isJoining = false) }
                        _events.send(MyClassDetailEvent.OpenMeet(result.data))
                    }
                    is AppResult.Failure -> {
                        updateMeet(sessionId) {
                            it.copy(isJoining = false, joinError = result.error)
                        }
                        // The room closed (or the session changed) since the last check.
                        if ((result.error as? AppError.Server)?.status == HTTP_FORBIDDEN) {
                            checkMeet(sessionId, keepJoinError = true)
                        }
                    }
                }
            }
        }

        /** No browser or Meet app could take the link. */
        fun onMeetLinkNotOpened() {
            val meet = _uiState.value.meet ?: return
            updateMeet(meet.sessionId) { it.copy(cannotOpenLink = true) }
        }

        /**
         * Looks for a meeting the teacher just opened, at once and then every
         * [INSTANT_MEETING_POLL_MS] like the web. The screen runs it inside
         * `repeatOnLifecycle(STARTED)`, so it only polls while the page is visible.
         */
        suspend fun watchInstantMeeting() {
            while (true) {
                onCheckInstantMeeting()
                delay(INSTANT_MEETING_POLL_MS)
            }
        }

        fun onCheckInstantMeeting() {
            if (instantMeetingJob?.isActive == true) return
            val state = _uiState.value
            if (state.isNotFound || state.studentClass?.isReadOnly == true) {
                // Only an active class can have one.
                _uiState.update { it.copy(instantMeeting = InstantMeetingUiState()) }
                return
            }
            updateInstantMeeting { it.copy(isChecking = true) }
            instantMeetingJob =
                viewModelScope.launch {
                    val result = sessionRepository.getActiveInstantMeeting(classId)
                    updateInstantMeeting { current ->
                        when (result) {
                            is AppResult.Success ->
                                InstantMeetingUiState(
                                    meeting = result.data,
                                    cannotOpenLink =
                                        current.cannotOpenLink && result.data == current.meeting,
                                )
                            is AppResult.Failure ->
                                current.copy(
                                    // The room of a class the student may no longer read goes away.
                                    meeting =
                                        current.meeting.takeUnless { result.error.isDenied },
                                    isChecking = false,
                                    error = result.error,
                                )
                        }
                    }
                }
        }

        fun onJoinInstantMeeting() {
            val url =
                _uiState.value.instantMeeting.meeting
                    ?.joinUrl ?: return
            updateInstantMeeting { it.copy(cannotOpenLink = false) }
            viewModelScope.launch { _events.send(MyClassDetailEvent.OpenInstantMeeting(url)) }
        }

        fun onInstantMeetingNotOpened() = updateInstantMeeting { it.copy(cannotOpenLink = true) }

        private fun updateInstantMeeting(
            transform: (InstantMeetingUiState) -> InstantMeetingUiState,
        ) = _uiState.update { it.copy(instantMeeting = transform(it.instantMeeting)) }

        // endregion

        private fun isBusy(): Boolean = _uiState.value.let { it.isLoading || it.isRefreshing }

        private fun now(): Instant = Instant.ofEpochMilli(clock.nowMillis())

        private suspend fun fetch() {
            _uiState.update { it.copy(now = now()) }
            coroutineScope {
                val attendance = async { loadAttendance() }
                val studentClass = fetchClass()
                val classError = _uiState.value.error
                when {
                    // Offline or no server: the other calls would only wait for the same answer.
                    classError.isUnreachable -> {
                        attendance.cancel()
                        _uiState.update {
                            it.copy(
                                isSessionsLoading = false,
                                sessionsError = classError,
                                attendanceError = classError,
                            )
                        }
                    }
                    studentClass != null -> {
                        launch { loadConflicts(studentClass) }
                        loadSessions(studentClass)
                        attendance.await()
                    }
                    else -> attendance.await()
                }
            }
            _uiState.update { it.copy(isLoading = false, isRefreshing = false) }
        }

        /** The class as loaded now, or as cached when loading failed; null when it is gone. */
        private suspend fun fetchClass(): StudentClass? =
            when (val result = repository.getMyClass(classId)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(studentClass = result.data, isLoading = false, error = null)
                    }
                    result.data
                }
                is AppResult.Failure -> {
                    val error = result.error
                    if (error.isNotFound) {
                        meetJob?.cancel()
                        instantMeetingJob?.cancel()
                    }
                    _uiState.update {
                        if (error.isNotFound) {
                            // A class the student left must not stay on screen from the cache.
                            it.copy(
                                studentClass = null,
                                sessions = null,
                                selectedSessionId = null,
                                meet = null,
                                instantMeeting = InstantMeetingUiState(),
                                isLoading = false,
                                error = error,
                            )
                        } else {
                            it.copy(isLoading = false, error = error)
                        }
                    }
                    if (error.isNotFound) null else _uiState.value.studentClass
                }
            }

        private suspend fun loadSessions(studentClass: StudentClass) {
            _uiState.update { it.copy(isSessionsLoading = true) }
            val zone = ZoneId.systemDefault()
            val window =
                sessionWindow(
                    startDate = studentClass.startDate,
                    endDate = studentClass.endDate,
                    today = now().atZone(zone).toLocalDate(),
                    zone = zone,
                )
            when (val result = sessionRepository.getSessions(classId, window.from, window.to)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            sessions = result.data,
                            isSessionsLoading = false,
                            sessionsError = null,
                        )
                    }
                    keepOrPickSelection()
                }
                is AppResult.Failure ->
                    _uiState.update {
                        it.copy(isSessionsLoading = false, sessionsError = result.error)
                    }
            }
        }

        private suspend fun loadAttendance() {
            when (val result = sessionRepository.getMyAttendance()) {
                is AppResult.Success ->
                    _uiState.update { it.copy(allAttendance = result.data, attendanceError = null) }
                is AppResult.Failure ->
                    _uiState.update { it.copy(attendanceError = result.error) }
            }
        }

        /** Only upcoming overlaps matter; a failure just leaves the notice out, as it is optional. */
        private suspend fun loadConflicts(studentClass: StudentClass) {
            val zone = ZoneId.systemDefault()
            val now = now()
            val window =
                sessionWindow(
                    startDate = studentClass.startDate,
                    endDate = studentClass.endDate,
                    today = now.atZone(zone).toLocalDate(),
                    zone = zone,
                )
            val from = maxOf(now, window.from)
            if (!window.to.isAfter(from)) {
                _uiState.update { it.copy(conflicts = emptyList()) }
                return
            }
            val result = sessionRepository.getScheduleConflicts(from, window.to)
            if (result is AppResult.Success) _uiState.update { it.copy(conflicts = result.data) }
        }

        /**
         * Keeps the open session if it is still there (re-reading its room, which may have changed),
         * or opens the next one when nothing is open yet.
         */
        private fun keepOrPickSelection() {
            val state = _uiState.value
            val sessions = state.sessions.orEmpty()
            val selected =
                state.selectedSessionId?.let { id ->
                    sessions.firstOrNull { it.id == id }
                }
            when {
                selected != null && selected.hasMeet -> checkMeet(selected.id)
                selected != null -> {
                    meetJob?.cancel()
                    _uiState.update { it.copy(meet = null) }
                }
                state.selectedSessionId != null -> {
                    meetJob?.cancel()
                    _uiState.update { it.copy(selectedSessionId = null, meet = null) }
                }
                else -> state.nextSession?.let { select(it.id) }
            }
        }

        private fun select(sessionId: String) {
            meetJob?.cancel()
            val session = _uiState.value.sessions?.firstOrNull { it.id == sessionId }
            _uiState.update { it.copy(selectedSessionId = sessionId, meet = null) }
            if (session?.hasMeet == true) checkMeet(sessionId)
        }

        private fun checkMeet(
            sessionId: String,
            keepJoinError: Boolean = false,
        ) {
            meetJob?.cancel()
            _uiState.update { state ->
                val current = state.meet?.takeIf { it.sessionId == sessionId }
                state.copy(
                    meet =
                        (current ?: MeetUiState(sessionId)).copy(
                            isChecking = true,
                            error = null,
                            joinError = if (keepJoinError) current?.joinError else null,
                            cannotOpenLink = false,
                        ),
                )
            }
            meetJob =
                viewModelScope.launch {
                    val result = sessionRepository.getMeetStatus(sessionId)
                    updateMeet(sessionId) {
                        when (result) {
                            is AppResult.Success ->
                                it.copy(status = result.data, isChecking = false, error = null)
                            is AppResult.Failure ->
                                it.copy(isChecking = false, error = result.error)
                        }
                    }
                }
        }

        /** Changes the room state only while the same session is still open. */
        private fun updateMeet(
            sessionId: String,
            transform: (MeetUiState) -> MeetUiState,
        ) {
            _uiState.update { state ->
                val meet = state.meet
                if (meet?.sessionId == sessionId) state.copy(meet = transform(meet)) else state
            }
        }
    }

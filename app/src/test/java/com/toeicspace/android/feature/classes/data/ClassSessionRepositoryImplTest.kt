package com.toeicspace.android.feature.classes.data

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.model.AuthUser
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.feature.classes.data.remote.ClassroomApiService
import com.toeicspace.android.feature.classes.data.repository.ClassSessionRepositoryImpl
import com.toeicspace.android.feature.classes.domain.AttendanceStatus
import com.toeicspace.android.feature.classes.domain.InstantMeeting
import com.toeicspace.android.feature.classes.domain.MeetState
import com.toeicspace.android.feature.classes.domain.MeetStatus
import com.toeicspace.android.feature.classes.domain.SessionMode
import com.toeicspace.android.feature.classes.domain.SessionStatus
import com.toeicspace.android.testing.FakeSessionRepository
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.time.Instant
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.milliseconds

class ClassSessionRepositoryImplTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    private val server = MockWebServer()
    private val student =
        AuthUser(id = "u1", fullName = "Minh Anh", email = "a@x.vn", role = UserRole.User)
    private val session = FakeSessionRepository(isOnboardingCompleted = true, user = student)
    private lateinit var repository: ClassSessionRepositoryImpl

    private val from = Instant.parse("2026-09-01T00:00:00.123Z")
    private val to = Instant.parse("2026-12-31T00:00:00Z")

    @Before
    fun setUp() {
        server.start()
        val api =
            Retrofit
                .Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(ClassroomApiService::class.java)
        repository = ClassSessionRepositoryImpl(api, session, json)
    }

    @After
    fun tearDown() = server.close()

    private fun respond(
        body: String,
        code: Int = 200,
    ) = server.enqueue(
        MockResponse
            .Builder()
            .code(code)
            .addHeader("Content-Type", "application/json")
            .body(body)
            .build(),
    )

    @Test
    fun `sessions are asked for the class with UTC bounds and the largest page`() =
        runTest {
            respond(page(listOf(ONLINE_SESSION), total = 1))

            repository.getSessions("c1", from, to)

            val url = server.takeRequest().url
            assertEquals("/classroom/api/v1/class-sessions", url.encodedPath)
            assertEquals("c1", url.queryParameter("classId"))
            assertEquals("2026-09-01T00:00:00Z", url.queryParameter("from"))
            assertEquals("2026-12-31T00:00:00Z", url.queryParameter("to"))
            assertEquals("1", url.queryParameter("page"))
            assertEquals("100", url.queryParameter("pageSize"))
        }

    @Test
    fun `the open meeting is read from the class, none open is a success without one`() =
        runTest {
            respond(
                """{"id":"m1","classId":"c1","teacherId":"t1","status":"Active",
                "meetingUrl":"https://meet.google.com/abc-defg-hij",
                "createdAt":"2026-12-26T02:00:00Z","endedAt":null,"canEnd":false,
                "conferenceEndConfirmed":false}""",
            )
            server.enqueue(MockResponse.Builder().code(204).build())

            val open = repository.getActiveInstantMeeting("c1")
            val none = repository.getActiveInstantMeeting("c1")

            assertEquals(
                AppResult.Success(
                    InstantMeeting(
                        id = "m1",
                        startedAt = Instant.parse("2026-12-26T02:00:00Z"),
                        joinUrl = "https://meet.google.com/abc-defg-hij",
                    ),
                ),
                open,
            )
            assertEquals(AppResult.Success(null), none)
            assertEquals(
                "/classroom/api/v1/classes/c1/meetings/instant/active",
                server.takeRequest().url.encodedPath,
            )
        }

    @Test
    fun `a meeting link that is not a Google Meet room is not opened`() =
        runTest {
            listOf(
                "https://meet.google.com.evil.test/abc-defg-hij",
                "https://user@meet.google.com/abc-defg-hij",
                "http://meet.google.com/abc-defg-hij",
                "https://meet.google.com/landing",
            ).forEach { url ->
                respond("""{"id":"m1","status":"Active","meetingUrl":"$url"}""")

                val result = repository.getActiveInstantMeeting("c1") as AppResult.Success

                assertEquals("m1", result.data?.id)
                assertNull(result.data?.joinUrl)
            }
        }

    @Test
    fun `not being enrolled is an error, not a class without a meeting`() =
        runTest {
            respond("""{"code":"class_not_found","status":404}""", code = 404)

            assertEquals(
                AppResult.Failure(AppError.Server("CLASS_NOT_FOUND", status = 404)),
                repository.getActiveInstantMeeting("c1"),
            )
        }

    @Test
    fun `sessions map times, mode, status and make-up`() =
        runTest {
            respond(page(listOf(OFFLINE_SESSION, ONLINE_SESSION), total = 2))

            val result = repository.getSessions("c1", from, to) as AppResult.Success
            val (online, offline) = result.data

            assertEquals("s1", online.id)
            assertEquals(Instant.parse("2026-12-08T11:00:00Z"), online.startAt)
            assertEquals(SessionMode.ONLINE, online.mode)
            assertEquals(SessionStatus.SCHEDULED, online.status)
            assertTrue(online.hasMeet)
            assertEquals("s2", offline.id)
            // No offset: read as UTC, the way Classroom stores it.
            assertEquals(Instant.parse("2026-12-10T11:00:00Z"), offline.startAt)
            assertEquals(SessionMode.OFFLINE, offline.mode)
            assertEquals(SessionStatus.CANCELLED, offline.status)
            assertEquals("P.201", offline.roomName)
            assertEquals("Nghỉ lễ", offline.cancellationReason)
            assertTrue(offline.isMakeup)
        }

    @Test
    fun `sessions are read page by page until all are in, then cached`() =
        runTest {
            respond(page(listOf(ONLINE_SESSION), total = 101, pageSize = 100))
            respond(page(listOf(OFFLINE_SESSION), total = 101, pageSize = 100, page = 2))

            val result = repository.getSessions("c1", from, to) as AppResult.Success

            assertEquals(2, result.data.size)
            assertEquals(2, server.requestCount)
            assertEquals(result.data, repository.cachedSessions("c1"))
            assertNull(repository.cachedSessions("c2"))
        }

    @Test
    fun `a server that never answers gives up as unreachable`() =
        runTest {
            repository.loadTimeout = 200.milliseconds
            server.enqueue(
                MockResponse
                    .Builder()
                    .headersDelay(5, TimeUnit.SECONDS)
                    .body("[]")
                    .build(),
            )

            val result = repository.getMyAttendance()

            assertEquals(AppResult.Failure(AppError.ServerUnreachable), result)
        }

    @Test
    fun `a failing page fails the whole list`() =
        runTest {
            respond("""{"code":"invalid_filter","status":400}""", code = 400)

            val result = repository.getSessions("c1", from, to)

            assertEquals(AppResult.Failure(AppError.Server("INVALID_FILTER", 400)), result)
        }

    @Test
    fun `attendance maps statuses and leaves unknown ones out`() =
        runTest {
            respond(
                """
                [
                  {"id":"r1","classSessionId":"s1","studentId":"u1","status":"Present","note":null,
                   "recordedBy":"t1","recordedAt":"2026-12-01T12:00:00Z","updatedAt":"2026-12-01T12:00:00Z"},
                  {"id":"r2","classSessionId":"s2","studentId":"u1","status":"Excused","note":"Ốm",
                   "recordedBy":"t1","recordedAt":"2026-12-03T12:00:00Z","updatedAt":"2026-12-03T12:00:00Z"},
                  {"id":"r3","classSessionId":"s3","studentId":"u1","status":"Teleported",
                   "recordedBy":"t1","recordedAt":"2026-12-04T12:00:00Z","updatedAt":"2026-12-04T12:00:00Z"}
                ]
                """.trimIndent(),
            )

            val result = repository.getMyAttendance() as AppResult.Success

            assertEquals(
                "/classroom/api/v1/students/me/attendance",
                server.takeRequest().url.encodedPath,
            )
            assertEquals(listOf("r2", "r1"), result.data.map { it.id })
            assertEquals(AttendanceStatus.EXCUSED, result.data.first().status)
            assertEquals("Ốm", result.data.first().note)
            assertEquals(result.data, repository.cachedAttendance())
        }

    @Test
    fun `meet status maps the room state and the join window`() =
        runTest {
            respond("""{"status":"Ready","errorCode":null,"canJoin":true}""")
            respond("""{"status":"NeedsConnection","errorCode":null,"canJoin":false}""")
            respond("""{"status":"Failed","errorCode":"teacher_ineligible","canJoin":true}""")

            assertEquals(
                AppResult.Success(MeetStatus(MeetState.READY, canJoin = true)),
                repository.getMeetStatus("s1"),
            )
            assertEquals(
                "/classroom/api/v1/class-sessions/s1/meet/status",
                server.takeRequest().url.encodedPath,
            )
            assertEquals(
                AppResult.Success(MeetStatus(MeetState.NEEDS_CONNECTION, canJoin = false)),
                repository.getMeetStatus("s1"),
            )
            // Only a ready room can be joined, whatever the flag says.
            assertEquals(
                AppResult.Success(MeetStatus(MeetState.FAILED, canJoin = false)),
                repository.getMeetStatus("s1"),
            )
        }

    @Test
    fun `meet link returns the url and refuses anything but https`() =
        runTest {
            respond("""{"url":"https://meet.google.com/abc-defg-hij"}""")
            respond("""{"url":"javascript:alert(1)"}""")

            assertEquals(
                AppResult.Success("https://meet.google.com/abc-defg-hij"),
                repository.getMeetLink("s1"),
            )
            assertEquals(
                "/classroom/api/v1/class-sessions/s1/meet/link",
                server.takeRequest().url.encodedPath,
            )
            assertEquals(AppResult.Failure(AppError.Unknown), repository.getMeetLink("s1"))
        }

    @Test
    fun `a closed room answers 403`() =
        runTest {
            respond("""{"code":"meet_link_unavailable","status":403}""", code = 403)

            assertEquals(
                AppResult.Failure(AppError.Server("MEET_LINK_UNAVAILABLE", 403)),
                repository.getMeetLink("s1"),
            )
        }

    @Test
    fun `conflicts ask for details and list both sides`() =
        runTest {
            respond(
                """
                {"affectedStudentCount":1,"conflictCount":1,"details":{"items":[
                  {"studentId":"u1",
                   "first":{"sessionId":"s1","classId":"c1","startAt":"2026-12-08T11:00:00Z","endAt":"2026-12-08T12:30:00Z"},
                   "second":{"sessionId":"x1","classId":"c2","startAt":"2026-12-08T12:00:00Z","endAt":"2026-12-08T13:00:00Z"},
                   "overlapStart":"2026-12-08T12:00:00Z","overlapEnd":"2026-12-08T12:30:00Z"}
                ],"page":1,"pageSize":100,"totalCount":1}}
                """.trimIndent(),
            )

            val result = repository.getScheduleConflicts(from, to) as AppResult.Success

            val url = server.takeRequest().url
            assertEquals("/classroom/api/v1/students/me/schedule-conflicts", url.encodedPath)
            assertEquals("1", url.queryParameter("detailsPage"))
            assertEquals(listOf("c1", "c2"), result.data.map { it.classId })
            assertEquals("x1", result.data.first().otherSessionId)
            assertEquals(Instant.parse("2026-12-08T12:00:00Z"), result.data.first().overlapStart)
        }

    private fun page(
        items: List<String>,
        total: Int,
        pageSize: Int = 100,
        page: Int = 1,
    ) = """{"items":[${items.joinToString(
        ",",
    )}],"page":$page,"pageSize":$pageSize,"totalCount":$total}"""

    private companion object {
        const val ONLINE_SESSION =
            """{"id":"s1","classId":"c1","classScheduleId":"sc1","teacherId":"t1","title":"Buổi 4",
            "sessionType":"Regular","startAt":"2026-12-08T11:00:00Z","endAt":"2026-12-08T12:30:00Z",
            "mode":"Online","roomId":null,"roomName":null,"status":"Scheduled","version":1}"""

        const val OFFLINE_SESSION =
            """{"id":"s2","classId":"c1","teacherId":"t1","title":"Buổi bù","sessionType":"Makeup",
            "startAt":"2026-12-10T11:00:00","endAt":"2026-12-10T12:30:00","mode":"Offline",
            "roomName":"P.201","centerName":"Cơ sở 1","status":"Cancelled","cancellationReason":"Nghỉ lễ"}"""
    }
}

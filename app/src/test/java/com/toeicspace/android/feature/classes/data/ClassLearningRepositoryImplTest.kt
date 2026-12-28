package com.toeicspace.android.feature.classes.data

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.classes.data.remote.ClassLearningApiService
import com.toeicspace.android.feature.classes.data.repository.ClassLearningRepositoryImpl
import com.toeicspace.android.feature.classes.domain.AssignmentKind
import com.toeicspace.android.feature.classes.domain.MaterialKind
import com.toeicspace.android.feature.classes.domain.ResultStatus
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class ClassLearningRepositoryImplTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    private val server = MockWebServer()
    private lateinit var repository: ClassLearningRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val api =
            Retrofit
                .Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(ClassLearningApiService::class.java)
        repository = ClassLearningRepositoryImpl(api, json)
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

    private fun <T> AppResult<T>.data() = (this as AppResult.Success).data

    private fun material(
        id: String,
        rest: String,
    ) =
        """{"id":"$id","title":"$id","status":"Published","createdAt":"2026-12-01T00:00:00Z",$rest}"""

    @Test
    fun `materials keep only what a student can open`() =
        runTest {
            respond(
                listOf(
                    material(
                        "m1",
                        """"kind":"File","fileName":"a.mp3","contentType":"audio/mpeg"""",
                    ),
                    material("m2", """"kind":"Link","externalUrl":"https://x.y/a?b=1""""),
                    material("m3", """"kind":"Link","externalUrl":"intent://evil""""),
                    material("m4", """"kind":"Quiz""""),
                ).joinToString(",", "[", "]"),
            )

            val materials = repository.getMaterials("c1").data()

            assertEquals(MATERIALS_C1, server.takeRequest().target)
            assertEquals(listOf("m1", "m2", "m3"), materials.map { it.id })
            assertEquals(MaterialKind.AUDIO, materials[0].kind)
            assertEquals("a.mp3", materials[0].file?.name)
            assertEquals("https://x.y/a?b=1", materials[1].linkUrl)
            assertNull(materials[2].linkUrl)
        }

    @Test
    fun `the class of a material is the first that shows it`() =
        runTest {
            respond("""{"code":"class_not_found"}""", code = 404)
            respond("""{"code":"forbidden_material"}""", code = 403)
            respond(material("m1", """"kind":"Link""""))

            assertEquals("c3", repository.findClass("m1", listOf("c1", "c2", "c3")).data())

            respond("", code = 404)
            assertNull(repository.findClass("m1", listOf("c1")).data())

            respond("", code = 500)
            val failure = repository.findClass("m1", listOf("c1", "c2")) as AppResult.Failure
            assertEquals(500, (failure.error as AppError.Server).status)
        }

    @Test
    fun `results join each assignment with its score`() =
        runTest {
            respond(RESULTS_JSON)

            val results = repository.getResults("c1").data()

            val expected = "/classroom/api/v1/students/me/classes/c1/results"
            assertEquals(expected, server.takeRequest().target)
            val (test, file, pending) = results.assignments
            assertEquals(AssignmentKind.TEST, test.kind)
            assertEquals(750, test.score?.toeicScore)
            assertEquals(ResultStatus.LATE, file.status)
            assertEquals(7.5, file.score?.points)
            assertEquals(2, file.turnCount)
            assertEquals(ResultStatus.PENDING, pending.status)
            assertNull(pending.score)
            assertEquals(2, results.scoredCount)
            assertEquals(90.0, results.attendancePercent)
            // Not published yet: the attempt is listed without its score.
            assertNull(results.history.single().score)
            assertEquals(1, results.trend.size)
        }

    @Test
    fun `the overview keeps coming sessions in order`() =
        runTest {
            respond(
                """{"studentId":"u1","enrolledClasses":[{"classId":"c1","code":"K1","name":"Lớp 1",
                "status":"Active","startDate":"2026-09-01","endDate":null,"teacherName":"Hà"}],
                "upcomingSessions":[
                {"sessionId":"s2","classId":"c1","title":"B","startAt":"2026-12-28T01:00:00Z",
                "endAt":"2026-12-28T02:00:00Z","mode":"Online","status":"Scheduled"},
                {"sessionId":"s1","classId":"c1","title":"A","startAt":"2026-12-27T01:00:00Z",
                "endAt":"2026-12-27T02:00:00Z","mode":"Offline","roomName":"P1",
                "status":"Scheduled"}],
                "attendanceSummary":{"totalRecorded":4,"presentCount":2,"lateCount":1,
                "absentCount":1,"excusedCount":0}}""",
            )

            val overview = repository.getOverview().data()

            assertEquals(
                "/classroom/api/v1/students/me/workspace?daysAhead=14",
                server.takeRequest().target,
            )
            assertEquals(listOf("c1"), overview.classes.map { it.id })
            assertEquals(listOf("s1", "s2"), overview.sessions.map { it.id })
            assertEquals("s1", overview.nextSessionByClass["c1"]?.id)
            assertEquals(75, overview.attendance.attendedPercent)
        }

    private companion object {
        const val MATERIALS_C1 = "/classroom/api/v1/classes/c1/materials"
        const val RESULTS_JSON =
            """{"class":{"classId":"c1"},"studentId":"u1",
            "summary":{"assigned":3,"completed":3,"overdue":0,"completionRate":100,
            "averagePercent":75.4,"cells":[
            {"assignmentId":"a3","status":"Pending","scorePercent":null,"attemptCount":1},
            {"assignmentId":"a1","status":"Completed","scorePercent":75.8,"rawScore":750,
            "correct":160,"total":200,"attemptCount":1},
            {"assignmentId":"a2","status":"Late","scorePercent":75,"manualScore":7.5,"maxScore":10,
            "attemptCount":0,"submissionCount":2}]},
            "assignments":[{"id":"a1","title":"Đề 1","kind":"Test","dueAt":null},
            {"id":"a2","title":"Email","kind":"FileAssignment"},
            {"id":"a3","title":"Part 5","kind":"PracticeSet"}],
            "history":[{"attemptId":"h1","assignmentId":"a3","assignmentTitle":"Part 5",
            "title":"Part 5","submittedAt":"2026-12-02T00:00:00Z","scoreVisible":false,
            "scorePercent":null,"durationSeconds":60}],
            "trend":[{"at":"2026-12-01T00:00:00Z","scorePercent":75.8,"assignmentTitle":"Đề 1"}],
            "attendance":{"present":9,"rate":90,"history":[]}}"""
    }
}

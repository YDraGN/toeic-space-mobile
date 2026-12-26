package com.toeicspace.android.feature.classes.data

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.classes.data.remote.AssignmentApiService
import com.toeicspace.android.feature.classes.data.remote.AssignmentUploadApiService
import com.toeicspace.android.feature.classes.data.repository.ClassAssignmentRepositoryImpl
import com.toeicspace.android.feature.classes.domain.AssignmentAvailability
import com.toeicspace.android.feature.classes.domain.AssignmentKind
import com.toeicspace.android.feature.classes.domain.PickedFile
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
import java.io.FileNotFoundException
import java.io.InputStream
import java.util.concurrent.CopyOnWriteArrayList

class ClassAssignmentRepositoryImplTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    private val server = MockWebServer()
    private val content = "x".repeat(200_000)
    private val reader =
        object : AssignmentFileReader {
            override fun describe(uri: String): PickedFile? = null

            override fun open(uri: String): InputStream =
                if (uri == "gone") throw FileNotFoundException() else content.byteInputStream()
        }
    private lateinit var repository: ClassAssignmentRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val retrofit =
            Retrofit
                .Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
        repository =
            ClassAssignmentRepositoryImpl(
                retrofit.create(AssignmentApiService::class.java),
                retrofit.create(AssignmentUploadApiService::class.java),
                reader,
                json,
            )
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

    @Test
    fun `the list maps kinds and leaves out one this version does not know`() =
        runTest {
            respond(
                """[$TEST_JSON,
                {"id":"a2","classId":"c1","title":"Email","kind":"FileAssignment",
                "availableFrom":"2026-12-01T00:00:00Z","availability":"Closed","maxScore":10},
                {"id":"a3","classId":"c1","title":"?","kind":"Interview",
                "availableFrom":"2026-12-01T00:00:00Z"}]""",
            )

            val list = repository.getAssignments("c1").data()

            assertEquals(BASE, server.takeRequest().url.encodedPath)
            assertEquals(listOf(AssignmentKind.TEST, AssignmentKind.FILE), list.map { it.kind })
            assertEquals(AssignmentAvailability.NOT_YET_OPEN, list.first().availability)
            assertEquals(200, list.first().questionCount)
            assertNull(list.last().dueAt)
        }

    @Test
    fun `an assignment missing from the list is not found`() =
        runTest {
            respond("[$TEST_JSON]")

            val result = repository.getAssignment("c1", "other") as AppResult.Failure

            assertEquals(404, (result.error as AppError.Server).status)
        }

    @Test
    fun `no comment is an empty answer, not an error`() =
        runTest {
            server.enqueue(MockResponse.Builder().code(204).build())
            assertNull(repository.getFeedback("c1", "a1").data())

            respond("""{"text":" Tốt ","authorId":"t1","updatedAt":"2026-12-20T00:00:00Z"}""")
            assertEquals("Tốt", repository.getFeedback("c1", "a1").data()?.text)

            respond("""{"status":404,"code":"assignment_not_found"}""", code = 404)
            val missing = repository.getFeedback("c1", "a1") as AppResult.Failure
            assertEquals("ASSIGNMENT_NOT_FOUND", (missing.error as AppError.Server).code)
        }

    @Test
    fun `grades stay hidden until they are published`() =
        runTest {
            respond(history(published = false))
            val hidden = repository.getSubmissions("c1", "a1").data()
            assertTrue(hidden.versions.all { it.grade == null })
            assertNull(hidden.officialSubmissionId)

            respond(history(published = true))
            val shown = repository.getSubmissions("c1", "a1").data()
            assertEquals(listOf(2, 1), shown.versions.map { it.version })
            assertEquals(
                8.5,
                shown.versions
                    .last()
                    .grade
                    ?.score ?: 0.0,
                0.0,
            )
            assertEquals(
                "Tốt",
                shown.versions
                    .last()
                    .grade
                    ?.feedback,
            )
            assertTrue(shown.versions.first().isLate)
            assertEquals("s1", shown.officialSubmissionId)
        }

    @Test
    fun `an upload streams the whole file as a form part and reports progress`() =
        runTest {
            respond("""{"id":"f1","fileName":"bài làm.pdf","sizeBytes":200000}""")
            val progress = CopyOnWriteArrayList<Float>()
            val file = PickedFile("ok", "bài làm.pdf", content.length.toLong())

            repository.uploadFile("c1", "a1", file, progress::add).data()

            val request = server.takeRequest()
            val body = request.body!!.utf8()
            assertEquals("$BASE/a1/submission-files", request.url.encodedPath)
            assertTrue("name=\"file\"; filename=\"bài làm.pdf\"" in body)
            assertTrue(content in body)
            assertEquals(1f, progress.last())
            assertEquals(progress.sorted(), progress.toList())
        }

    @Test
    fun `a file that disappeared fails instead of crashing`() =
        runTest {
            val result = repository.uploadFile("c1", "a1", PickedFile("gone", "a.pdf", 5)) { }

            assertTrue(result is AppResult.Failure)
        }

    @Test
    fun `handing in sends the request id with the files`() =
        runTest {
            respond("""{"id":"s1","version":1,"submittedAt":"2026-12-20T00:00:00Z"}""")

            repository.submit("c1", "a1", "r1", listOf("f1", "f2")).data()

            assertEquals(
                """{"requestId":"r1","fileIds":["f1","f2"]}""",
                server.takeRequest().body?.utf8(),
            )
        }

    private companion object {
        const val BASE = "/classroom/api/v1/classes/me/enrolled/c1/assignments"
        const val TEST_JSON =
            """{"id":"a1","classId":"c1","title":"Mock","instructions":null,"kind":"Test",
            "sourceId":"x","sourceTitle":"ETS","questionCount":200,"durationMinutes":120,
            "availableFrom":"2026-12-30T00:00:00Z","dueAt":"2026-12-31T00:00:00Z","isOpen":false,
            "maxAttempts":2,"hasSubmitted":false,"closeAt":null,"maxScore":null,
            "availability":"NotYetOpen"}"""

        fun history(published: Boolean) =
            """{"maxAttempts":3,"usedAttempts":2,"remainingAttempts":1,"canSubmit":true,
            "canUpload":true,"status":"Late","isGradePublished":$published,
            "effectiveSubmissionId":"s1","maxScore":10,"pendingFiles":[],"versions":[
            {"id":"s1","version":1,"submittedAt":"2026-12-20T00:00:00Z","status":"Submitted",
            "files":[],"grade":{"score":8.5,"gradedBy":"t","gradedAt":"2026-12-21T00:00:00Z",
            "feedback":{"text":"Tốt","authorId":"t","updatedAt":"2026-12-21T00:00:00Z"}}},
            {"id":"s2","version":2,"submittedAt":"2026-12-22T00:00:00Z","status":"Late",
            "files":[],"grade":null}]}"""
    }
}

package com.toeicspace.android.feature.profile.data

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.profile.data.remote.TeacherApplicationApiService
import com.toeicspace.android.feature.profile.data.repository.TeacherApplicationRepositoryImpl
import com.toeicspace.android.feature.profile.domain.TeacherApplication
import com.toeicspace.android.feature.profile.domain.TeacherApplicationStatus
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.time.Instant

class TeacherApplicationRepositoryImplTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    private val server = MockWebServer()
    private lateinit var repository: TeacherApplicationRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val api =
            Retrofit
                .Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(TeacherApplicationApiService::class.java)
        repository = TeacherApplicationRepositoryImpl(api, json)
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
    fun `an account that never applied has no status`() =
        runTest {
            respond(
                """{"open":true,"isTeacher":false,"instructions":"","status":null,""" +
                    """"reviewNote":null,"submittedAt":null}""",
            )

            val result = repository.getMyApplication()

            assertEquals(PATH, server.takeRequest().target)
            val expected = TeacherApplication(isOpen = true, isTeacher = false)
            assertEquals(AppResult.Success(expected), result)
        }

    @Test
    fun `a rejection comes with its reason`() =
        runTest {
            respond(
                """{"open":false,"isTeacher":false,"instructions":"Guide","status":"Rejected",""" +
                    """"reviewNote":"Add a certificate","submittedAt":"2026-12-01T02:03:04.5Z"}""",
            )

            val expected =
                TeacherApplication(
                    isOpen = false,
                    isTeacher = false,
                    instructions = "Guide",
                    status = TeacherApplicationStatus.REJECTED,
                    reviewNote = "Add a certificate",
                    submittedAt = Instant.parse("2026-12-01T02:03:04.5Z"),
                )
            assertEquals(AppResult.Success(expected), repository.getMyApplication())
        }

    @Test
    fun `an unknown status is a failure, not an account that never applied`() =
        runTest {
            respond("""{"open":true,"isTeacher":false,"instructions":"","status":"OnHold"}""")

            assertEquals(AppResult.Failure(AppError.Unknown), repository.getMyApplication())
        }

    @Test
    fun `applying sends the trimmed statement and accepts the bare id`() =
        runTest {
            respond("\"0b8f6f0e-7f0c-4f43-9d0b-3a5b1f1f2c11\"")

            assertEquals(AppResult.Success(Unit), repository.apply("  My experience\n"))

            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals(PATH, request.target)
            assertEquals("""{"statement":"My experience"}""", request.body?.utf8())
        }

    @Test
    fun `refusals keep their code and field errors their field`() =
        runTest {
            respond("""{"status":409,"code":"already_pending"}""", code = 409)
            assertEquals(
                AppResult.Failure(AppError.Server(code = "ALREADY_PENDING", status = 409)),
                repository.apply("text"),
            )

            respond(
                """{"status":400,"code":"VALIDATION_ERROR","errors":{"Statement":["Too long"]}}""",
                code = 400,
            )
            assertEquals(
                AppResult.Failure(AppError.Validation(mapOf("statement" to listOf("Too long")))),
                repository.apply("text"),
            )
        }

    private companion object {
        const val PATH = "/identity/api/v1/me/teacher-application"
    }
}

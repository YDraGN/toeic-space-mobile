package com.toeicspace.android.feature.vocabulary.data

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.vocabulary.data.remote.WordImportApiService
import com.toeicspace.android.feature.vocabulary.data.repository.WordImportRepositoryImpl
import com.toeicspace.android.feature.vocabulary.domain.ImportFormat
import com.toeicspace.android.feature.vocabulary.domain.ImportItem
import com.toeicspace.android.feature.vocabulary.domain.ImportProblem
import com.toeicspace.android.feature.vocabulary.domain.PartOfSpeech
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class WordImportRepositoryImplTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    private val server = MockWebServer()
    private lateinit var repository: WordImportRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val api =
            Retrofit
                .Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(WordImportApiService::class.java)
        repository = WordImportRepositoryImpl(api, json)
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

    private fun RecordedRequest.json() = json.parseToJsonElement(body!!.utf8()).jsonObject

    @Test
    fun `the preview sends either text or json and keeps every mark`() =
        runTest {
            respond(
                """{"items":[{"headword":"agenda","meaningVi":"lịch họp","partOfSpeech":"Noun",
                "line":1,"duplicate":true,"existing":true},{"headword":"venue","meaningVi":null,
                "partOfSpeech":null,"line":2,"duplicate":false,"existing":false}],
                "rejected":[{"line":3,"text":"123","code":"no_latin_letter"},
                {"line":4,"text":"?","code":"something_new"}]}""",
            )

            val result = repository.preview("agenda - lịch họp", ImportFormat.LIST)

            val preview = (result as AppResult.Success).data
            assertEquals(PartOfSpeech.NOUN, preview.items[0].item.partOfSpeech)
            assertTrue(preview.items[0].isDuplicate && preview.items[0].isExisting)
            assertEquals(null, preview.items[1].item.partOfSpeech)
            assertEquals(
                listOf(ImportProblem.NO_LATIN_LETTER, ImportProblem.OTHER),
                preview.rejected.map { it.problem },
            )
            val request = server.takeRequest()
            assertEquals(
                "/content/api/v1/vocabulary/me/words/import/parse",
                request.url.encodedPath,
            )
            assertEquals(setOf("text"), request.json().keys)

            respond("""{"status":400,"code":"invalid_import_json"}""", code = 400)
            val invalid = repository.preview("[", ImportFormat.JSON) as AppResult.Failure
            assertEquals("INVALID_IMPORT_JSON", (invalid.error as AppError.Server).code)
            assertEquals(setOf("json"), server.takeRequest().json().keys)
        }

    @Test
    fun `an import sends the items as previewed and reads the failed rows`() =
        runTest {
            respond(
                """{"created":1,"updated":2,"items":[],
                "failed":[{"index":1,"headword":"zz","code":"meaning_missing"}]}""",
            )

            val result =
                repository.importWords(
                    listOf(
                        ImportItem("agenda", "lịch họp", partOfSpeech = PartOfSpeech.NOUN),
                        ImportItem("zz"),
                    ),
                    folderId = "f1",
                    foldersFromCategories = false,
                )

            val saved = (result as AppResult.Success).data
            assertEquals(1, saved.created)
            assertEquals(2, saved.updated)
            assertEquals(1, saved.failed.single().index)
            assertEquals(ImportProblem.MEANING_MISSING, saved.failed.single().problem)
            val body = server.takeRequest().json()
            assertEquals("f1", body.getValue("folderId").jsonPrimitive.content)
            assertTrue("tzOffset" in body)
            val items = body.getValue("items").jsonArray.map { it.jsonObject }
            assertEquals("Noun", items[0].getValue("partOfSpeech").jsonPrimitive.content)
            assertFalse("meaningVi" in items[1])
        }
}

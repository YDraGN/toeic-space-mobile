package com.toeicspace.android.feature.vocabulary.data

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.database.OfflineOwner
import com.toeicspace.android.feature.vocabulary.data.local.WordOriginStore
import com.toeicspace.android.feature.vocabulary.data.remote.LibraryApiService
import com.toeicspace.android.feature.vocabulary.data.repository.LibraryRepositoryImpl
import com.toeicspace.android.feature.vocabulary.domain.FlashcardMark
import com.toeicspace.android.feature.vocabulary.domain.LibraryFilter
import com.toeicspace.android.feature.vocabulary.domain.PartOfSpeech
import com.toeicspace.android.feature.vocabulary.domain.WordDraft
import com.toeicspace.android.feature.vocabulary.domain.WordField
import com.toeicspace.android.feature.vocabulary.domain.WordOrigin
import com.toeicspace.android.feature.vocabulary.domain.WordStatus
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.InMemoryVocabularyLocalStore
import com.toeicspace.android.testing.TestUser
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class LibraryRepositoryImplTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    private val server = MockWebServer()
    private lateinit var repository: LibraryRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val api =
            Retrofit
                .Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(LibraryApiService::class.java)
        val session =
            FakeSessionRepository(isOnboardingCompleted = true, user = TestUser, isGuest = false)
        val origins = WordOriginStore(InMemoryVocabularyLocalStore(), OfflineOwner(session))
        repository = LibraryRepositoryImpl(api, origins, json)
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

    private fun <T> AppResult<T>.data() = (this as AppResult.Success).data

    @Test
    fun `a word keeps the place it was first saved from until it is removed`() =
        runTest {
            respond(SAVED_JSON)
            assertEquals(
                WordOrigin.NEWS,
                repository.saveWord("w1", origin = WordOrigin.NEWS).data().origin,
            )
            respond(SAVED_JSON)
            assertEquals(
                WordOrigin.NEWS,
                repository.saveWord("w1", origin = WordOrigin.GRAMMAR).data().origin,
            )

            server.enqueue(MockResponse.Builder().code(204).build())
            repository.removeWord("s1")
            respond(SAVED_JSON)
            assertEquals(
                WordOrigin.GRAMMAR,
                repository.saveWord("w1", origin = WordOrigin.GRAMMAR).data().origin,
            )
        }

    @Test
    fun `the library maps its counts and orders the folders`() =
        runTest {
            respond(
                """{"total":5,"unfiled":{"wordCount":2,"learning":0,"mastered":0,"due":0},"mistakes":4,
                "folders":[{"id":"b","name":"B","order":2,"wordCount":1,"due":1},
                {"id":"a","name":"A","order":1,"wordCount":2,"due":0}]}""",
            )

            val library = repository.getLibrary().data()

            assertEquals(listOf("a", "b"), library.folders.map { it.id })
            assertEquals(2, library.unfiled)
            assertEquals(4, library.mistakes)
        }

    @Test
    fun `each filter asks for its own words`() =
        runTest {
            respond(PAGE_JSON)
            val page = repository.getWords(LibraryFilter.Folder("f1"), " agenda ", 1).data()
            val folder = server.takeRequest().url
            assertEquals("f1", folder.queryParameter("folderId"))
            assertEquals("agenda", folder.queryParameter("search"))
            assertNull(folder.queryParameter("unfiled"))
            val word = page.words.single()
            assertEquals("s1", word.savedWordId)
            assertEquals(WordStatus.LEARNING, word.status)
            assertTrue(word.isDue)
            assertNull(word.note)
            assertTrue(page.hasMore)

            respond(PAGE_JSON)
            repository.getWords(LibraryFilter.Unfiled, "", 2)
            val unfiled = server.takeRequest().url
            assertEquals("true", unfiled.queryParameter("unfiled"))
            assertNull(unfiled.queryParameter("search"))
            assertEquals("2", unfiled.queryParameter("page"))
        }

    @Test
    fun `mistakes come from their own endpoint`() =
        runTest {
            respond(
                """{"items":[{"word":$WORD_JSON,"progress":{"status":"New","isDue":false},
                "savedWordId":null,"mistakeCount":3}],"page":1,"pageSize":30,"totalCount":1}""",
            )

            val page = repository.getWords(LibraryFilter.Mistakes, "ignored", 1).data()

            val url = server.takeRequest().url
            assertEquals("/content/api/v1/vocabulary/me/mistakes", url.encodedPath)
            assertEquals(3, page.words.single().mistakeCount)
            assertNull(page.words.single().savedWordId)
            assertFalse(page.hasMore)
        }

    @Test
    fun `moving out of a folder sends an explicit null and nothing about the note`() =
        runTest {
            respond(SAVED_JSON)
            repository.moveWord("s1", null).data()
            val move = server.takeRequest()
            assertEquals("PUT", move.method)
            assertEquals(JsonNull, move.json().getValue("folderId"))
            assertFalse("note" in move.json())

            respond(SAVED_JSON)
            repository.updateNote("s1", " nhớ kỹ ").data()
            val note = server.takeRequest().json()
            assertEquals("nhớ kỹ", note.getValue("note").jsonPrimitive.content)
            assertFalse("folderId" in note)
        }

    @Test
    fun `a private word sends the part of speech by name and leaves blanks out`() =
        runTest {
            respond(SAVED_JSON, code = 201)
            val draft =
                WordDraft(" agenda ", "", PartOfSpeech.PHRASE, "lịch họp", null, "", "", null)

            repository.addCustomWord(draft).data()

            val body = server.takeRequest().json()
            assertEquals("agenda", body.getValue("headword").jsonPrimitive.content)
            assertEquals("Phrase", body.getValue("partOfSpeech").jsonPrimitive.content)
            assertFalse("example" in body)
            assertFalse("folderId" in body)
        }

    @Test
    fun `deleting accepts an empty answer and a taken name keeps its code`() =
        runTest {
            server.enqueue(MockResponse.Builder().code(204).build())
            assertEquals(AppResult.Success(Unit), repository.removeWord("s1"))
            assertEquals("DELETE", server.takeRequest().method)

            respond("""{"status":409,"code":"folder_name_taken"}""", code = 409)
            val taken = repository.createFolder("Part 7") as AppResult.Failure
            assertEquals("FOLDER_NAME_TAKEN", (taken.error as AppError.Server).code)
        }

    @Test
    fun `lookup reports roadmap and already saved words`() =
        runTest {
            respond(
                """{"text":"agenda","kind":"word","headword":"agenda","partOfSpeech":"Noun",
                "meaningVi":"lịch họp","phonetic":"","sources":{},"complete":true,"aiUsed":false,
                "existing":{"savedWordId":"s1","folderId":null},"officialWordId":"w1"}""",
            )

            val found = repository.lookup(" agenda ").data()

            assertEquals(
                "agenda",
                server
                    .takeRequest()
                    .json()["text"]
                    ?.jsonPrimitive
                    ?.content,
            )
            assertEquals("w1", found.officialWordId)
            assertEquals(PartOfSpeech.NOUN, found.partOfSpeech)
            assertNull(found.phonetic)
            assertTrue(found.isAlreadySaved)
        }

    @Test
    fun `the words of a lesson tell which are saved and how well they are known`() =
        runTest {
            respond(
                """[{"word":$WORD_JSON,"savedWordId":"s1",
                "progress":{"status":"New","repetitions":0,"isDue":false}},
                {"word":{"id":"w2","headword":"venue"},"savedWordId":null,
                "progress":{"status":"Learning","repetitions":2,"isDue":false}},
                {"word":{"id":"w3","headword":"attend"},
                "progress":{"status":"Learning","repetitions":0,"isDue":false}},
                {"word":{"id":"w4","headword":"budget"},
                "progress":{"status":"Mastered","repetitions":5,"isDue":true}}]""",
            )

            val words = repository.getSetWords("set1").data()
            assertEquals(mapOf("w1" to "s1"), words.savedWordIds)
            assertEquals(
                mapOf(
                    "w2" to FlashcardMark.KNOWN,
                    "w3" to FlashcardMark.LEARNING,
                    "w4" to FlashcardMark.LEARNING,
                ),
                words.marks,
            )
            assertEquals("set1", server.takeRequest().url.queryParameter("setId"))
        }

    @Test
    fun `an AI fill reads the new word and which fields were added`() =
        runTest {
            respond(
                """{"id":"s1","word":{"id":"w1","headword":"agenda","meaningVi":"lịch họp",
                "example":"The agenda is ready."},"filled":["example","exampleVi","unknown"]}""",
            )

            val result = repository.aiFill("s1").data()

            assertEquals("The agenda is ready.", result.word.example)
            assertEquals(listOf(WordField.EXAMPLE, WordField.EXAMPLE_VI), result.filled)
            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals(
                "/content/api/v1/vocabulary/me/words/s1/ai-fill",
                request.url.encodedPath,
            )
            assertTrue(request.url.queryParameter("tzOffset") != null)
        }

    private companion object {
        const val WORD_JSON =
            """{"id":"w1","headword":"agenda","partOfSpeech":"Noun","meaningVi":"lịch họp"}"""
        const val SAVED_JSON =
            """{"id":"s1","folderId":null,"note":"","savedAt":"2026-12-01T00:00:00Z","isCustom":false,
            "word":$WORD_JSON,"progress":{"status":"Learning","intervalDays":1,"repetitions":1,
            "dueOn":"2026-12-01","isDue":true,"lastReviewedAt":null}}"""
        const val PAGE_JSON = """{"items":[$SAVED_JSON],"page":1,"pageSize":30,"totalCount":31}"""
    }
}

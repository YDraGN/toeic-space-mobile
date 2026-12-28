package com.toeicspace.android.feature.grammar.data

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.grammar.data.remote.GrammarApiService
import com.toeicspace.android.feature.grammar.data.repository.GrammarRepositoryImpl
import com.toeicspace.android.feature.grammar.domain.GrammarDiagram
import com.toeicspace.android.feature.grammar.domain.LessonPart
import com.toeicspace.android.feature.grammar.domain.QuestionKind
import com.toeicspace.android.testing.InMemoryGrammarLocalStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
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

class GrammarRepositoryImplTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    private val server = MockWebServer()
    private val store = InMemoryGrammarLocalStore()

    // Never advanced: the delayed progress resync does not run during these tests.
    private val idleScope = CoroutineScope(StandardTestDispatcher())
    private lateinit var repository: GrammarRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        repository = newRepository()
    }

    private fun newRepository(): GrammarRepositoryImpl {
        val api =
            Retrofit
                .Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(GrammarApiService::class.java)
        return GrammarRepositoryImpl(api, store, json, idleScope)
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
    fun `a topic is read with its theory, words and blocks in unit order`() =
        runTest {
            respond(TOPIC_JSON)

            val result = repository.getTopic(1)

            assertEquals("/content/api/v1/grammar/topics/01", server.takeRequest().url.encodedPath)
            val fetched = (result as AppResult.Success).data
            assertFalse(fetched.fromCache)
            val topic = fetched.data
            assertEquals("Cấu trúc câu tiếng Anh căn bản", topic.title)
            assertEquals(listOf("qc-1", "qc-2"), topic.quickChecks.map { it.key })
            assertEquals("CĐ01.1", topic.quickChecks.first().unitCode)
            assertEquals(
                QuestionKind.CHOICE,
                topic.quickChecks
                    .first()
                    .questions
                    .first()
                    .kind,
            )
            assertEquals(15, topic.miniTest.timeMinutes)
            assertEquals(12, topic.miniTest.passMark)
            // The passage counts once per gap.
            assertEquals(3, topic.miniTest.total)
            val diagram =
                topic.knowledge.units
                    .first()
                    .diagram as GrammarDiagram.Sequence
            assertEquals(listOf("S", "V"), diagram.boxes.map { it.label })
            assertTrue(diagram.boxes.first().highlight)
            assertEquals("arrive", topic.vocab.single().word)
        }

    @Test
    fun `a topic opened before is read from the device when the server cannot be reached`() =
        runTest {
            respond(TOPIC_JSON)
            repository.getTopic(1)
            server.close()

            val result = repository.getTopic(1)

            val fetched = (result as AppResult.Success).data
            assertTrue(fetched.fromCache)
            assertEquals("01", fetched.data.key)
        }

    @Test
    fun `a missing topic is an error, never an old copy`() =
        runTest {
            respond("""{"status":404,"code":"grammar_topic_not_found"}""", code = 404)

            val result = repository.getTopic(45)

            assertEquals(404, ((result as AppResult.Failure).error as AppError.Server).status)
        }

    @Test
    fun `signed-in progress comes from me-progress`() =
        runTest {
            respond(PROGRESS_JSON)

            repository.refreshProgress(signedIn = true)

            assertEquals(
                "/content/api/v1/grammar/me/progress",
                server.takeRequest().url.encodedPath,
            )
            val progress = repository.progress.value
            assertTrue(progress.isLoaded)
            assertTrue(progress.isSignedIn)
            assertEquals(1, progress.completedTopics)
            assertEquals(4, progress.reviewCount)
            assertEquals(LessonPart.EXERCISES, progress.current?.lessonPart)
            assertTrue(progress.lesson(1)?.completed == true)
            assertEquals(8, progress.stage("01").requiredTopics)
        }

    @Test
    fun `a guest's block scores stay on the device and keep the best`() =
        runTest {
            repository.refreshProgress(signedIn = false)
            respond(GUEST_ATTEMPT.replace("SCORE", "2"))
            respond(GUEST_ATTEMPT.replace("SCORE", "1"))

            repository.submitTopicBlock(1, "mt", mapOf("m1" to JsonPrimitive("A")))
            val second = repository.submitTopicBlock(1, "mt", mapOf("m1" to JsonPrimitive("B")))

            val request = server.takeRequest()
            assertEquals("/content/api/v1/grammar/topics/01/attempts", request.url.encodedPath)
            assertEquals("""{"block":"mt","answers":{"m1":"A"}}""", request.body?.utf8())
            assertFalse((second as AppResult.Success).data.saved)
            val lesson = repository.progress.value.lesson(1)!!
            assertEquals(2, lesson.miniTest?.correct)
            assertTrue(lesson.miniTestPassed)
            assertFalse(repository.progress.value.isSignedIn)

            // A new repository (app restart) reads the guest's copy back.
            val restarted = newRepository()
            restarted.refreshProgress(signedIn = false)
            assertEquals(
                2,
                restarted.progress.value
                    .lesson(1)
                    ?.miniTest
                    ?.correct,
            )
        }

    @Test
    fun `a signed-in attempt takes the lesson the server returns`() =
        runTest {
            respond(PROGRESS_JSON)
            repository.refreshProgress(signedIn = true)
            respond(
                """{"attemptId":"77","results":{"q1":{"correct":true,"explanation":{"signal":"s","rule":"r"}}},
                "score":1,"total":2,"best":1,"saved":true,
                "lesson":{"theoryDone":true,"quickCheckUnits":{"1":{"correct":1,"total":2}},
                "quickCheck":{"correct":1,"total":2}}}""",
            )

            val result = repository.submitTopicBlock(4, "qc-1", mapOf("q1" to JsonPrimitive("C")))

            val attempt = (result as AppResult.Success).data
            assertEquals("r", attempt.results["q1"]?.explanation?.rule)
            assertEquals(
                1,
                repository.progress.value
                    .lesson(4)
                    ?.quickCheckUnits
                    ?.get("1")
                    ?.correct,
            )
            assertTrue(store.values.keys.none { it.startsWith("guest") })
        }

    @Test
    fun `a guest confirms a part on the device without calling the server`() =
        runTest {
            repository.refreshProgress(signedIn = false)

            val result = repository.confirmPart(2, LessonPart.THEORY)

            assertTrue(result is AppResult.Success)
            assertEquals(0, server.requestCount)
            assertTrue(
                repository.progress.value
                    .lesson(2)
                    ?.theoryDone == true,
            )
        }

    @Test
    fun `a signed-in confirmation that fails is undone`() =
        runTest {
            respond(PROGRESS_JSON)
            repository.refreshProgress(signedIn = true)
            server.takeRequest()
            respond("""{"status":500}""", code = 500)

            val result = repository.confirmPart(2, LessonPart.VOCAB)

            val request = server.takeRequest()
            assertEquals("/content/api/v1/grammar/me/topics/02/complete", request.url.encodedPath)
            assertEquals("""{"part":"vocab"}""", request.body?.utf8())
            assertTrue(result is AppResult.Failure)
            assertFalse(
                repository.progress.value
                    .lesson(2)
                    ?.vocabDone == true,
            )
        }

    @Test
    fun `the position is saved once per change when signed in`() =
        runTest {
            respond(PROGRESS_JSON)
            repository.refreshProgress(signedIn = true)
            server.takeRequest()
            respond("""{"current":{"topic":"05","part":"vocab","anchor":""}}""")

            repository.rememberPosition(5, LessonPart.VOCAB)
            repository.rememberPosition(5, LessonPart.VOCAB)

            val request = server.takeRequest()
            assertEquals("PUT", request.method)
            assertEquals("/content/api/v1/grammar/me/position", request.url.encodedPath)
            assertEquals(2, server.requestCount)
            assertEquals(
                "05",
                repository.progress.value.current
                    ?.topic,
            )
        }

    @Test
    fun `a single answer is graded and a reveal brings the full explanation`() =
        runTest {
            respond("""{"correct":false,"explanation":null,"saved":false}""")
            respond(
                """{"questionId":"cd01-mt-14","answer":["1-C","2-E"],
                "explanation":{"signal":"s","rule":"r","whyWrong":[{"option":"B","reason":"no"}],"quickNote":"n"}}""",
            )

            val answer = repository.answerQuestion("cd01-qc-1-01", JsonPrimitive("A"))
            val reveal = repository.revealQuestion("cd01-mt-14")

            val answerRequest = server.takeRequest()
            assertEquals(
                "/content/api/v1/grammar/questions/cd01-qc-1-01/answer",
                answerRequest.url.encodedPath,
            )
            assertEquals("""{"value":"A"}""", answerRequest.body?.utf8())
            assertFalse((answer as AppResult.Success).data.correct)
            assertNull(answer.data.explanation)
            val revealed = (reveal as AppResult.Success).data
            assertEquals(listOf("1-C", "2-E"), revealed.answer)
            assertEquals("no", revealed.whyWrong.single().reason)
            assertEquals("n", revealed.quickNote)
        }

    @Test
    fun `a locked stage test answers with its error code`() =
        runTest {
            respond("""{"status":403,"code":"stage_locked","detail":"locked"}""", code = 403)

            val result = repository.submitStageTest("01", emptyMap())

            val error = (result as AppResult.Failure).error as AppError.Server
            assertEquals("STAGE_LOCKED", error.code)
            assertEquals(403, error.status)
        }

    @Test
    fun `mistakes are grouped by unit`() =
        runTest {
            respond(
                """[{"unitCode":"CĐ01.1","unitTitle":"Thành phần của câu","topic":"01",
                "questions":[{"questionId":"cd01-qc-1-01","block":"qc-1","wrongCount":2,"topic":"01","stage":null}]}]""",
            )

            val result = repository.getMistakes()

            val group = (result as AppResult.Success).data.single()
            assertEquals("CĐ01.1", group.unitCode)
            assertEquals(2, group.questions.single().wrongCount)
        }

    private companion object {
        val TOPIC_JSON =
            """
            {"topic":"01","stage":"01","title":"Cấu trúc câu tiếng Anh căn bản","version":"v1",
             "knowledge":{"code":"CĐ01","number":1,"stage":"01","title":"t","goals":["g"],"summary":["s"],
               "units":[{"number":"1","code":"CĐ01.1","title":"Thành phần của câu","mainIdea":"m",
                 "diagram":{"kind":"slot","title":"d","memoryHook":"h","cells":[
                   {"label":"S","text":"Our team","tone":"lime","highlight":true},
                   {"label":"V","text":"sends","tone":"lime","highlight":true}]},
                 "unknownField":1}]},
             "vocab":{"entries":[{"id":"cd01-v-01","word":"arrive","ipa":"/a/","partOfSpeech":"v","meaning":"đến",
               "collocations":[],"example":{"sentence":"They arrive.","translation":"Họ đến."},"wordFamily":[],
               "level":"A2","theme":"travel","isReview":false,"usedInGrammar":true}]},
             "exercises":{"topic":"01",
               "quickChecks":{
                 "CĐ01.2":[{"id":"q3","kind":"order","prompt":"p","pieces":["a","b"]}],
                 "CĐ01.1":[{"id":"q1","kind":"mcq5","prompt":"p -------","options":["a","b","c","d"]},
                           {"id":"q2","kind":"newkind","prompt":"p"}]},
               "miniTest":{"questionCount":3,"timeMinutes":15,"passMark":12,"questions":[
                 {"id":"m1","kind":"wordform","prompt":"p","baseWord":"help"},
                 {"id":"m2","kind":"cloze6","prompt":"p","passage":"{{1}} {{2}}","subQuestions":[
                   {"id":"m2-2","position":2,"kind":"grammar","options":["a","b"]},
                   {"id":"m2-1","position":1,"kind":"sentence","options":["a","b"]}]}]}}}
            """.trimIndent()

        val PROGRESS_JSON =
            """
            {"stats":{"completedTopics":1,"reviewCount":4,"progressPercent":2},
             "current":{"topic":"02","part":"exercises","anchor":""},
             "lessons":{"01":{"theoryDone":true,"vocabDone":true,"miniTest":{"correct":13,"total":15},
               "miniTestPassed":true,"passMark":12,"completed":true,"quickCheckUnits":{}}},
             "stages":{"01":{"unlocked":false,"best":null,"passed":false,"total":45,"passMark":36,
               "requirement":{"completed":1,"required":8,"total":9}}}}
            """.trimIndent()

        const val GUEST_ATTEMPT =
            """{"attemptId":"g.abc","results":{},"score":SCORE,"total":2,"passMark":2,"best":null,"saved":false}"""
    }
}

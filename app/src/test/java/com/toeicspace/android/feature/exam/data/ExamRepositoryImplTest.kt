package com.toeicspace.android.feature.exam.data

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.exam.data.remote.ExamApiService
import com.toeicspace.android.feature.exam.data.remote.MediaUrlResolver
import com.toeicspace.android.feature.exam.data.repository.ExamRepositoryImpl
import com.toeicspace.android.feature.exam.domain.AnswerOption
import com.toeicspace.android.feature.exam.domain.AttemptMode
import com.toeicspace.android.feature.exam.domain.AttemptStatus
import com.toeicspace.android.feature.exam.domain.PracticeSelection
import com.toeicspace.android.feature.exam.domain.PracticeSetKind
import com.toeicspace.android.feature.exam.domain.RetakeScope
import com.toeicspace.android.feature.exam.domain.TestProgressStatus
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.HttpUrl.Companion.toHttpUrl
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

class ExamRepositoryImplTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    private val server = MockWebServer()
    private lateinit var repository: ExamRepositoryImpl

    /** Device clock 10 s behind the server's `serverNow` of the fixtures. */
    private val deviceNow = SERVER_NOW_MILLIS - 10_000

    @Before
    fun setUp() {
        server.start()
        val api =
            Retrofit
                .Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(ExamApiService::class.java)
        val base = "http://api.test/".toHttpUrl()
        repository =
            ExamRepositoryImpl(
                api = api,
                json = json,
                media = MediaUrlResolver { url -> url?.let { base.resolve(it)?.toString() } },
                clock = { deviceNow },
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

    @Test
    fun `tests are read from one page of the catalogue`() =
        runTest {
            respond(
                """{"items":[{"id":"t1","code":"ETS-2026-TEST-01","title":"ETS 2026 Test 1","category":"ETS 2026","totalQuestions":200,"durationMinutes":120,"status":"Active"}],"pageIndex":1,"totalCount":1}""",
            )

            val tests = (repository.getTests() as AppResult.Success).data

            val request = server.takeRequest()
            assertEquals("/assessment/api/v1/tests", request.url.encodedPath)
            assertEquals("100", request.url.queryParameter("pageSize"))
            assertEquals("ETS 2026", tests.single().category)
            assertEquals(120, tests.single().durationMinutes)
        }

    @Test
    fun `practice sets of a part are asked as PartN and sorted for display`() =
        runTest {
            respond(
                """{"items":[
                {"id":"s2","code":"P5-T","title":"Thì động từ","kind":"Topic","part":"Part5","durationMinutes":10,"orderIndex":0,"questionCount":12,"status":"Active"},
                {"id":"s1","code":"P5-L1","title":"Cấp 1","kind":"Level","part":"Part5","level":1,"targetScore":450,"durationMinutes":10,"orderIndex":0,"questionCount":20,"status":"Active"}
                ]}""",
            )

            val sets = (repository.getPracticeSets(part = 5) as AppResult.Success).data

            assertEquals("Part5", server.takeRequest().url.queryParameter("part"))
            assertEquals(listOf("s1", "s2"), sets.map { it.id })
            assertEquals(PracticeSetKind.LEVEL, sets.first().kind)
            assertEquals(5, sets.first().part)
            assertEquals(450, sets.first().targetScore)
        }

    @Test
    fun `starting a mock test sends FullTest without parts and maps the attempt`() =
        runTest {
            respond(ATTEMPT_JSON)

            val attempt =
                (
                    repository.startTestAttempt(
                        "t1",
                        AttemptMode.FULL_TEST,
                        parts = listOf(1),
                    ) as AppResult.Success
                ).data

            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/assessment/api/v1/tests/t1/attempts", request.url.encodedPath)
            assertEquals("""{"mode":"FullTest"}""", request.body?.utf8())
            assertEquals(AttemptMode.FULL_TEST, attempt.mode)
            assertEquals(AttemptStatus.IN_PROGRESS, attempt.status)
            assertEquals(10_000L, attempt.serverOffsetMillis)
            assertEquals(2, attempt.questions.size)
            val first = attempt.questions.first()
            assertEquals(AnswerOption.B, first.userAnswer)
            assertEquals(3, first.options.size)
            assertEquals("http://api.test/assessment/api/v1/practice-media/abc", first.audioUrl)
            assertEquals(
                "http://api.test/assessment/api/v1/practice-media/p1<image_split>https://cdn.test/p2.png",
                attempt.passages.single().imageUrl,
            )
            assertTrue(attempt.isTimed)
        }

    @Test
    fun `part practice of a test sends the sorted parts`() =
        runTest {
            respond(ATTEMPT_JSON)

            repository.startTestAttempt(
                "t1",
                AttemptMode.PRACTICE,
                parts = listOf(7, 5),
                restart = true,
            )

            assertEquals(
                """{"mode":"Practice","parts":[5,7],"restart":true}""",
                server.takeRequest().body?.utf8(),
            )
        }

    @Test
    fun `a practice set start sends the generation fence and the selection`() =
        runTest {
            respond(ATTEMPT_JSON)

            repository.startSetAttempt(
                "s1",
                expectedGeneration = 3,
                selection = PracticeSelection.MISTAKES,
            )

            val request = server.takeRequest()
            assertEquals("/assessment/api/v1/practice-sets/s1/attempts", request.url.encodedPath)
            assertEquals(
                """{"expectedGeneration":3,"selection":"Mistakes"}""",
                request.body?.utf8(),
            )
        }

    @Test
    fun `saving an answer sends the revision fence and caps the time spent`() =
        runTest {
            respond(
                """{"questionId":"q1","userAnswer":"C","revision":5,"lastActivityAt":"2026-11-29T08:00:00Z","timeSpentSeconds":40}""",
            )

            val saved =
                (
                    repository.saveAnswer(
                        attemptId = "a1",
                        questionId = "q1",
                        answer = AnswerOption.C,
                        expectedRevision = 4,
                        mutationId = "m1",
                        timeSpentSeconds = 9_999,
                    ) as AppResult.Success
                ).data

            val request = server.takeRequest()
            assertEquals("PUT", request.method)
            assertEquals("/assessment/api/v1/attempts/a1/answers/q1", request.url.encodedPath)
            assertEquals(
                """{"answer":"C","expectedRevision":4,"mutationId":"m1","timeSpentSeconds":3600}""",
                request.body?.utf8(),
            )
            assertEquals(5L, saved.revision)
            assertEquals(AnswerOption.C, saved.userAnswer)
        }

    @Test
    fun `a locked answer surfaces the server code`() =
        runTest {
            respond("""{"status":409,"code":"answer_locked","title":"Conflict"}""", code = 409)

            val result = repository.saveAnswer("a1", "q1", AnswerOption.A, 1, "m1")

            val error = (result as AppResult.Failure).error as AppError.Server
            assertEquals("ANSWER_LOCKED", error.code)
            assertEquals(409, error.status)
        }

    @Test
    fun `submit maps scaled scores, CEFR and parts`() =
        runTest {
            respond(RESULT_JSON)

            val result = (repository.submitAttempt("a1") as AppResult.Success).data

            assertEquals(
                "/assessment/api/v1/attempts/a1/submit",
                server.takeRequest().url.encodedPath,
            )
            assertEquals(785, result.score.totalScaled)
            assertEquals("C1", result.score.cefr?.level)
            assertEquals(listOf(1, 5), result.byPart.map { it.part })
            assertNull(result.answers.last().isCorrect)
        }

    @Test
    fun `review merges every reveal row`() =
        runTest {
            respond(
                ATTEMPT_JSON.replace("\"reveal\":{\"questions\":[],\"passages\":[]}", REVEAL_JSON),
            )

            val attempt = (repository.getReview("a1") as AppResult.Success).data

            assertEquals(
                "/assessment/api/v1/attempts/a1/review",
                server.takeRequest().url.encodedPath,
            )
            val reveal = attempt.reveal.questions.single()
            assertEquals(AnswerOption.A, reveal.correctAnswer)
            assertFalse(reveal.isCorrect!!)
            assertEquals(
                "Bản dịch",
                attempt.reveal.passages
                    .single()
                    .translation,
            )
        }

    @Test
    fun `retake asks for the wrong questions`() =
        runTest {
            respond(ATTEMPT_JSON)

            repository.retakeAttempt("a1", RetakeScope.WRONG)

            assertEquals("""{"scope":"Wrong"}""", server.takeRequest().body?.utf8())
        }

    @Test
    fun `history pages are filtered by mode and status`() =
        runTest {
            respond(
                """{"items":[{"id":"a1","mode":"FullTest","status":"Completed","title":"Test 1","source":{"kind":"Test","id":"t1","code":"T1","title":"Test 1"},"parts":[1,2,3,4,5,6,7],"startTime":"2026-11-28T08:00:00Z","durationSeconds":6000,"questionCount":200,"answered":190,"correct":150,"totalScaled":785}],"pageIndex":1,"totalCount":30,"hasNextPage":true}""",
            )

            val page =
                (
                    repository.getHistory(
                        1,
                        AttemptMode.FULL_TEST,
                        AttemptStatus.COMPLETED,
                    ) as AppResult.Success
                ).data

            val url = server.takeRequest().url
            assertEquals("FullTest", url.queryParameter("mode"))
            assertEquals("Completed", url.queryParameter("status"))
            assertEquals("20", url.queryParameter("pageSize"))
            assertTrue(page.hasNextPage)
            assertEquals(785, page.items.single().totalScaled)
        }

    @Test
    fun `progress and stats are keyed and normalised`() =
        runTest {
            respond(
                """[{"testId":"t1","status":"InProgress","activeAttemptId":"a1","activeMode":"FullTest","answeredCount":50,"totalQuestions":200,"completedCount":0}]""",
            )
            respond(
                """{"testsCompleted":1,"testsTotal":4,"questionsAnswered":200,"correctRate":0.75,"byPart":[{"part":2,"answered":25,"correct":20},{"part":1,"answered":6,"correct":5}],"scoreTrend":[{"attemptId":"a0","totalScaled":600},{"attemptId":"a1","totalScaled":null},{"attemptId":"a2","totalScaled":700}],"recent":[]}""",
            )

            val progress = (repository.getTestsProgress() as AppResult.Success).data
            val stats = (repository.getStats() as AppResult.Success).data

            assertEquals(TestProgressStatus.IN_PROGRESS, progress.getValue("t1").status)
            assertEquals(AttemptMode.FULL_TEST, progress.getValue("t1").activeMode)
            assertEquals(listOf(1, 2), stats.byPart.map { it.part })
            assertEquals(listOf(600, 700), stats.scoreTrend)
        }

    @Test
    fun `a guest gets Unauthorized-shaped errors through`() =
        runTest {
            respond("""{"status":401,"title":"Unauthorized"}""", code = 401)

            val result = repository.getStats()

            assertEquals(401, ((result as AppResult.Failure).error as AppError.Server).status)
        }

    private companion object {
        const val SERVER_NOW_MILLIS = 1_795_939_200_000L // 2026-11-29T08:00:00Z

        const val ATTEMPT_JSON = """{
            "id":"a1","mode":"FullTest","status":"InProgress","title":"ETS 2026 Test 1",
            "source":{"kind":"Test","id":"t1","code":"T1","title":"ETS 2026 Test 1","category":null,"part":null,"level":null,"targetScore":null},
            "testId":"t1","practiceSetId":null,"parts":[1,2,3,4,5,6,7],
            "startTime":"2026-11-29T07:00:00Z","lastActivityAt":"2026-11-29T07:59:00Z","expiresAt":"2026-12-06T07:59:00Z",
            "deadline":"2026-11-29T09:00:00Z","timeLimitSeconds":7200,"serverNow":"2026-11-29T08:00:00Z",
            "questions":[
              {"id":"q1","sourceQuestionId":"b1","passageId":null,"part":2,"orderIndex":0,"questionNumber":7,"questionText":null,
               "optionA":"(A) Yes","optionB":"(B) No","optionC":"(C) Maybe","optionD":null,
               "audioUrl":"/assessment/api/v1/practice-media/abc","imageUrl":null,"userAnswer":"B","revision":2,"flagged":false,"checked":false,"timeSpentSeconds":0},
              {"id":"q2","sourceQuestionId":"b2","passageId":"p1","part":7,"orderIndex":1,"questionNumber":147,"questionText":"147. What is it?",
               "optionA":"a","optionB":"b","optionC":"c","optionD":"d","audioUrl":null,"imageUrl":null,"userAnswer":null,"revision":0,"flagged":true,"checked":false,"timeSpentSeconds":0}
            ],
            "passages":[{"id":"p1","part":7,"passageType":"email","title":null,"content":"<p>Hello</p>","audioUrl":null,
              "imageUrl":"/assessment/api/v1/practice-media/p1<image_split>https://cdn.test/p2.png","orderIndex":0}],
            "reveal":{"questions":[],"passages":[]}
        }"""

        const val REVEAL_JSON =
            """"reveal":{"questions":[{"questionId":"q1","correctAnswer":"A","userAnswer":"B","isCorrect":false,"explanation":"<b>A</b>","transcript":"Script<hr/>Dịch","history":[]}],"passages":[{"id":"p1","content":"<p>Hello</p>","translation":"Bản dịch"}]}"""

        const val RESULT_JSON = """{
            "attemptId":"a1","mode":"FullTest","status":"Completed","title":"Test 1",
            "source":{"kind":"Test","id":"t1","code":"T1","title":"Test 1"},"parts":[1,2,3,4,5,6,7],
            "startTime":"2026-11-29T07:00:00Z","endTime":"2026-11-29T08:40:00Z","durationSeconds":6000,
            "score":{"questionCount":200,"answered":195,"correct":160,"listeningCorrect":85,"listeningTotal":100,"readingCorrect":75,"readingTotal":100,
              "listeningScaled":420,"readingScaled":365,"totalScaled":785,"cefr":{"level":"C1","title":"Vững vàng cao cấp"}},
            "byPart":[{"part":5,"total":30,"answered":30,"correct":25},{"part":1,"total":6,"answered":6,"correct":6}],
            "answers":[{"questionId":"q1","sourceQuestionId":"b1","questionNumber":1,"part":1,"orderIndex":0,"userAnswer":"A","correctAnswer":"A","isCorrect":true,"flagged":false},
                       {"questionId":"q2","sourceQuestionId":"b2","questionNumber":101,"part":5,"orderIndex":1,"userAnswer":null,"correctAnswer":"C","isCorrect":null,"flagged":false}]
        }"""
    }
}

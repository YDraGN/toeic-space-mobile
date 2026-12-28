package com.toeicspace.android.feature.dictation.data

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.dictation.data.remote.DictationApiService
import com.toeicspace.android.feature.dictation.data.repository.DictationRepositoryImpl
import com.toeicspace.android.feature.dictation.domain.HintMode
import com.toeicspace.android.feature.dictation.domain.StageState
import com.toeicspace.android.feature.dictation.domain.WordStatus
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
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

class DictationRepositoryImplTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    private val server = MockWebServer()
    private lateinit var repository: DictationRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val api =
            Retrofit
                .Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(DictationApiService::class.java)
        repository = DictationRepositoryImpl(api, json, { NOW }, "https://api.test/")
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

    private fun bodyOf(request: RecordedRequest) =
        json.parseToJsonElement(request.body!!.utf8()).jsonObject

    @Test
    fun `roadmap maps levels and stage states in order`() =
        runTest {
            respond(ROADMAP_JSON)

            val roadmap = (repository.getRoadmap() as AppResult.Success).data

            assertEquals("/content/api/v1/dictation/roadmap", server.takeRequest().url.encodedPath)
            assertFalse(roadmap.authenticated)
            assertEquals(listOf(1, 2), roadmap.levels.map { it.level })
            val stages = roadmap.levels.first().stages
            assertEquals(listOf(StageState.DONE, StageState.CURRENT), stages.map { it.state })
            assertEquals(28, stages.first().itemCount)
            assertEquals(2, stages.first().stars)
        }

    @Test
    fun `continue stage is the current stage of the first level in progress`() =
        runTest {
            respond(ROADMAP_JSON)

            val roadmap = (repository.getRoadmap() as AppResult.Success).data
            val (level, stage) = roadmap.continueStage!!

            assertEquals(1, level.level)
            assertEquals(2, stage.number)
        }

    @Test
    fun `config is read once and kept`() =
        runTest {
            respond(CONFIG_JSON)

            val first = (repository.getConfig() as AppResult.Success).data
            val second = (repository.getConfig() as AppResult.Success).data

            assertEquals(1, server.requestCount)
            assertEquals("andrew", first.defaultVoice)
            assertEquals(listOf("andrew", "emma"), second.voices.map { it.key })
            assertEquals(3, first.cleanPassLevel)
        }

    @Test
    fun `a failed config is not kept, so the next call tries again`() =
        runTest {
            respond("{}", code = 503)
            respond(CONFIG_JSON)

            assertTrue(repository.getConfig() is AppResult.Failure)
            assertTrue(repository.getConfig() is AppResult.Success)
            assertEquals(2, server.requestCount)
        }

    @Test
    fun `exercises are read by level and course`() =
        runTest {
            respond(EXERCISES_JSON)

            val result =
                (
                    repository.getExercises(
                        level = 1,
                        courseId = 7,
                    ) as AppResult.Success
                ).data

            val request = server.takeRequest()
            assertEquals("/content/api/v1/dictation/exercises", request.url.encodedPath)
            assertEquals("1", request.url.queryParameter("level"))
            assertEquals("7", request.url.queryParameter("course"))
            assertEquals("Đồ ăn", result.courseTitle)
            assertEquals(listOf(1, 2), result.exercises.map { it.id })
            assertTrue(result.exercises.first().passed)
        }

    @Test
    fun `skeleton asks the server to pre-render at most four next sentences`() =
        runTest {
            respond(SKELETON_JSON)

            val skeleton =
                (
                    repository.getSkeleton(
                        5,
                        "andrew",
                        listOf(6, 7, 8, 9, 10, 11),
                    ) as AppResult.Success
                ).data

            val request = server.takeRequest()
            assertEquals("/content/api/v1/dictation/exercises/5/skeleton", request.url.encodedPath)
            assertEquals("andrew", request.url.queryParameter("voice"))
            assertEquals("6,7,8,9", request.url.queryParameter("next"))
            assertEquals(listOf(3, 7), skeleton.words.map { it.length })
            assertEquals(".", skeleton.words.last().after)
            assertEquals("Chuối được bán.", skeleton.translation)
            assertEquals(1, skeleton.notes.size)
        }

    @Test
    fun `skeleton without voice or next sends neither`() =
        runTest {
            respond(SKELETON_JSON)

            repository.getSkeleton(5, voice = "", next = emptyList())

            val request = server.takeRequest()
            assertNull(request.url.queryParameter("voice"))
            assertNull(request.url.queryParameter("next"))
        }

    @Test
    fun `check sends the typed text and maps word statuses`() =
        runTest {
            respond(CHECK_JSON)

            val check =
                (
                    repository.check(
                        1,
                        "  the food  ",
                        "andrew",
                        hintCount = 1,
                        assisted = true,
                    ) as AppResult.Success
                ).data

            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/content/api/v1/dictation/check", request.url.encodedPath)
            val body = bodyOf(request)
            assertEquals(1, body["itemId"]!!.jsonPrimitive.int)
            assertEquals("the food", body["userText"]!!.jsonPrimitive.content)
            assertEquals(1, body["hintCount"]!!.jsonPrimitive.int)
            assertTrue(body["assisted"]!!.jsonPrimitive.boolean)
            assertFalse(check.isCorrect)
            assertEquals(
                listOf(WordStatus.CORRECT, WordStatus.WRONG, WordStatus.MISSING),
                check.words.map { it.status },
            )
            assertEquals("food", check.words[1].typed)
            assertEquals("The bananas are", check.correctText)
        }

    @Test
    fun `hint sends the mode name the server expects`() =
        runTest {
            respond(
                """{"index":1,"total":7,"mode":"FirstLetter","length":7,"word":null,"letter":"b"}""",
            )

            val hint = (repository.hint(1, "The", HintMode.FIRST_LETTER) as AppResult.Success).data

            assertEquals(
                "FirstLetter",
                bodyOf(server.takeRequest())["mode"]!!.jsonPrimitive.content,
            )
            assertEquals(1, hint.index)
            assertEquals("b", hint.letter)
            assertNull(hint.word)
        }

    @Test
    fun `saving the learner state stamps the voice and leaves out empty sections`() =
        runTest {
            respond(STATE_JSON)

            repository.saveLearnerState(stars = mapOf("toeic-L1-S1-C1" to 2), voice = "emma")

            val request = server.takeRequest()
            assertEquals("PUT", request.method)
            assertEquals("/content/api/v1/dictation/me/state", request.url.encodedPath)
            val body = bodyOf(request)
            assertEquals(2, body["stars"]!!.jsonObject["toeic-L1-S1-C1"]!!.jsonPrimitive.int)
            assertEquals("emma", body["voice"]!!.jsonPrimitive.content)
            assertEquals(NOW, body["voiceUpdatedAt"]!!.jsonPrimitive.long)
            assertFalse("dailySeconds" in body)
        }

    @Test
    fun `learner state reads stars, seconds and voice`() =
        runTest {
            respond(STATE_JSON)

            val state = (repository.getLearnerState() as AppResult.Success).data

            assertEquals(3, state.stars["toeic-L1-S1-C1"])
            assertEquals(120, state.dailySeconds["2026-11-19"])
            assertEquals("emma", state.voice)
        }

    @Test
    fun `an unauthorised learner state call is a failure`() =
        runTest {
            respond("""{"status":401}""", code = 401)

            val result = repository.getLearnerState()

            assertEquals(401, ((result as AppResult.Failure).error as AppError.Server).status)
        }

    @Test
    fun `audio url points at the gateway with the voice`() {
        assertEquals(
            "https://api.test/content/api/v1/dictation/exercises/12/audio?voice=andrew",
            repository.audioUrl(12, "andrew"),
        )
        assertEquals(
            "https://api.test/content/api/v1/dictation/exercises/12/audio",
            repository.audioUrl(12, null),
        )
    }

    @Test
    fun `course vocab uses the lemma of an inflected word`() =
        runTest {
            respond(
                """{"course":{"id":1},"words":[
                    {"word":"sold","lemma":"sell","meaning":"bán","partOfSpeech":"verb","ipa":"/sel/","sentence":1},
                    {"word":"village","lemma":"village","meaning":"làng","sentence":2}]}""",
            )

            val words = (repository.getCourseVocab(1) as AppResult.Success).data

            assertEquals(listOf("sell", "village"), words.map { it.word })
            assertEquals(listOf(1, 2), words.map { it.sentence })
        }

    private companion object {
        const val NOW = 1_763_500_000_000L

        val CONFIG_JSON =
            """{"levels":[],"voices":[{"key":"andrew","name":"Andrew","accentLabel":"Mỹ","genderLabel":"Nam"},
            {"key":"emma","name":"Emma"}],"defaultVoice":"andrew","rateMin":-40,"rateMax":40,
            "rules":{"cleanPassLevel":3,"supportGatedLevel":3,"levelOneListHideStreak":5}}"""

        val ROADMAP_JSON =
            """{"authenticated":false,"itemCount":60,"passedCount":30,"levels":[
            {"level":2,"name":"Elementary","band":"250-400","cefr":"A2","itemCount":10,"passedCount":0,
             "stagesCompleted":0,"stars":0,"stages":[{"number":1,"courseId":9,"title":"B","itemIds":[50],
             "itemCount":10,"passedCount":0,"stars":0,"state":"Current"}]},
            {"level":1,"name":"Starter","band":"10-250","cefr":"A1","itemCount":50,"passedCount":30,
             "stagesCompleted":1,"stars":2,"stages":[
               {"number":2,"courseId":2,"title":"Two","itemIds":[29],"itemCount":22,"passedCount":2,
                "stars":0,"state":"Current","wordsPerSentence":4.7,"vocabCount":35},
               {"number":1,"courseId":1,"title":"One","itemIds":[1],"itemCount":28,"passedCount":28,
                "stars":2,"state":"Done","wordsPerSentence":6.8,"vocabCount":44}]}]}"""

        val EXERCISES_JSON =
            """{"level":1,"levelName":"Starter","levelBand":"10-250","subLevel":"",
            "course":{"id":7,"code":"c7","title":"Đồ ăn","pack":"toeic-250","level":1},"authenticated":true,
            "exercises":[{"id":1,"wordCount":7,"unlocked":true,"passed":true,"passedClean":true},
            {"id":2,"wordCount":5,"unlocked":true,"passed":false,"passedClean":false}]}"""

        val SKELETON_JSON =
            """{"words":[{"before":"","length":3,"after":""},{"before":"","length":7,"after":"."}],
            "wordCount":2,"translation":"Chuối được bán.","level":1,"keywords":[],
            "proof":{"algorithm":"PBKDF2-SHA256","iterations":20000,"salt":"x","digests":[]},
            "ipa":"/ðə/","notes":[{"id":"w1","text":"are","type":"Word","explanation":"Trợ động từ"}]}"""

        val CHECK_JSON =
            """{"accuracy":33.3,"isCorrect":false,"correctCount":1,"totalCount":3,"words":[
            {"text":"The","status":"Correct","typed":null},{"text":"bananas","status":"Wrong","typed":"food"},
            {"text":"are","status":"Missing","typed":""}],"correctText":"The bananas are",
            "translation":"Chuối","dryRun":false,"score":1,"bestAccuracy":33.3,"saved":false,"assisted":true,
            "passedClean":false,"unlocksNext":false,"nextUnlocked":false}"""

        val STATE_JSON =
            """{"stars":{"toeic-L1-S1-C1":3},"dailySeconds":{"2026-11-19":120},
            "settings":{"basic":null,"pro":null},"settingsUpdatedAt":0,"voice":"emma","voiceUpdatedAt":1,
            "sound":null,"soundUpdatedAt":0}"""
    }
}

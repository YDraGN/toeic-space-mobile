package com.toeicspace.android.feature.video.data

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.video.data.remote.VideoApiService
import com.toeicspace.android.feature.video.data.repository.VideoRepositoryImpl
import com.toeicspace.android.feature.video.domain.SubtitleFetch
import com.toeicspace.android.feature.video.domain.VideoTrack
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

@OptIn(ExperimentalCoroutinesApi::class)
class VideoRepositoryImplTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    private val server = MockWebServer()
    private lateinit var repository: VideoRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val api =
            Retrofit
                .Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(VideoApiService::class.java)
        repository = VideoRepositoryImpl(api, json)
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
    fun `catalog maps topics, cards and track counts`() =
        runTest {
            respond(
                """
                {"topics":[{"slug":"daily","title":"Daily life","tracks":{"easy":3,"medium":2,"hard":0},
                  "videos":[{"videoId":"abc","title":"Coffee","duration":245,"level":"x","channelTitle":"Ch",
                    "thumbnail":"https://i.ytimg.com/vi/abc/hqdefault.jpg","subtitleStatus":"available",
                    "difficulty":20,"cefr":"A2","track":"easy","levelSource":"subtitles"},
                    {"videoId":"def","track":""}],
                  "hasMore":true,"nextOffset":12}]}
                """.trimIndent(),
            )

            val topics = (repository.getCatalog() as AppResult.Success).data

            assertEquals("/content/api/v1/videos/catalog", server.takeRequest().url.encodedPath)
            val topic = topics.single()
            assertEquals(5, topic.totalCount)
            assertEquals(12, topic.nextOffset)
            assertEquals(VideoTrack.EASY, topic.videos[0].track)
            assertEquals(245, topic.videos[0].durationSeconds)
            assertEquals(null, topic.videos[1].track)
        }

    @Test
    fun `topic page sends offset and a limit within the backend range`() =
        runTest {
            respond(
                """{"slug":"daily","title":"Daily","videos":[],"hasMore":false,"nextOffset":0}""",
            )

            repository.getCatalogTopicPage("daily", offset = 24, limit = 99)

            val url = server.takeRequest().url
            assertEquals("/content/api/v1/videos/catalog/daily", url.encodedPath)
            assertEquals("24", url.queryParameter("offset"))
            assertEquals("30", url.queryParameter("limit"))
        }

    @Test
    fun `opening a video posts its id as the url`() =
        runTest {
            respond(
                """{"videoId":"abc","title":"Coffee","duration":245,"language":"en-orig",
                   "manual":[{"code":"en","name":"English"}],"auto":[{"code":"en-orig","name":"English (Original)"}]}""",
            )

            val video = (repository.openVideo("abc") as AppResult.Success).data

            val request = server.takeRequest()
            assertEquals("/content/api/v1/videos/resolve", request.url.encodedPath)
            assertEquals(
                "abc",
                json
                    .parseToJsonElement(
                        request.body!!.utf8(),
                    ).jsonObject["url"]!!
                    .jsonPrimitive.content,
            )
            assertEquals("en-orig", video.language)
            assertEquals(listOf("en-orig"), video.auto.map { it.code })
        }

    @Test
    fun `subtitles read the compact cue arrays and skip malformed cues`() =
        runTest {
            respond(
                """{"videoId":"abc","cues":{"en":[[0.5,2.1,"Hello there",[0,0.4]],[1],[3,1,"Bye"]],
                   "vi":[[0.5,2.1,"Xin chào"]]},"counts":{"en":2},"unavailable":["fr"],"levels":{}}""",
            )

            val fetch =
                (
                    repository.getSubtitles(
                        "abc",
                        listOf("en", "vi", "fr"),
                    ) as AppResult.Success
                ).data

            assertEquals("en,vi", server.takeRequest().url.queryParameter("langs"))
            val subtitles = (fetch as SubtitleFetch.Ready).subtitles
            assertEquals(listOf("Hello there", "Bye"), subtitles.cues["en"]!!.map { it.text })
            assertEquals(0.5, subtitles.cues["en"]!![0].start, 0.0)
            assertEquals(listOf("fr"), subtitles.unavailable)
        }

    @Test
    fun `a 202 answer means the subtitles are still preparing`() =
        runTest {
            respond("""{"status":"processing","retryAfter":3,"videoId":"abc"}""", code = 202)

            val fetch =
                (
                    repository.getSubtitles(
                        "abc",
                        listOf("en", "vi"),
                    ) as AppResult.Success
                ).data

            assertEquals(SubtitleFetch.Processing(3), fetch)
        }

    @Test
    fun `subtitle errors keep the backend code`() =
        runTest {
            respond("""{"code":"no_english","status":404}""", code = 404)

            val result = repository.getSubtitles("abc", listOf("en", "vi"))

            assertEquals(
                AppResult.Failure(AppError.Server(code = "NO_ENGLISH", status = 404)),
                result,
            )
        }

    @Test
    fun `progress is clamped to the duration and skipped without one`() =
        runTest {
            respond("""{"videoId":"abc","position":300,"percent":100,"completed":true}""")

            val saved =
                (
                    repository.saveWatchProgress(
                        "abc",
                        positionSeconds = 400.0,
                        durationSeconds = 300.0,
                    ) as AppResult.Success
                ).data

            val request = server.takeRequest()
            assertEquals("/content/api/v1/videos/me/progress/abc", request.url.encodedPath)
            val body = json.parseToJsonElement(request.body!!.utf8()).jsonObject
            assertEquals(300.0, body["position"]!!.jsonPrimitive.double, 0.0)
            assertTrue(saved.completed)

            assertTrue(repository.saveWatchProgress("abc", 10.0, 0.0) is AppResult.Failure)
            assertEquals(1, server.requestCount)
        }

    @Test
    fun `word card falls back to the basic gloss`() =
        runTest {
            respond(
                """{"word":"latte","ipa":"","partOfSpeech":"","synonyms":["", "coffee"],
                   "antonyms":[],"definitions":[{"partOfSpeech":"noun","definition":"Milky coffee.","example":""},
                   {"partOfSpeech":"noun","definition":" "}],"family":[],
                   "base":{"meaning":"cà phê sữa","ipa":"/ˈlɑːteɪ/","partOfSpeech":"noun","example":"","exampleTranslation":"",
                   "definition":"","source":"free","officialWordId":null}}""",
            )

            val info = (repository.getWordInfo("latte") as AppResult.Success).data

            assertEquals("latte", server.takeRequest().url.queryParameter("w"))
            assertEquals("/ˈlɑːteɪ/", info.ipa)
            assertEquals("noun", info.partOfSpeech)
            assertEquals("cà phê sữa", info.meaning)
            assertEquals(1, info.definitions.size)
            assertEquals(listOf("coffee"), info.synonyms)
        }

    @Test
    fun `my videos keep the list entry id apart from the video id`() =
        runTest {
            respond(
                """{"mine":[{"id":"11111111-1111-1111-1111-111111111111","videoId":"abc","title":"Coffee",
                   "duration":245,"language":"en","isPublic":true,"openCount":2,"mine":true,"userName":"Lan",
                   "userAvatar":"","shareCount":1,"thumbnail":"https://i.ytimg.com/vi/abc/hqdefault.jpg",
                   "lastOpenedAt":"2026-12-01T00:00:00Z"}],
                   "shared":[{"id":"2","videoId":"def","userName":"Minh","shareCount":3}]}""",
            )

            val videos = (repository.getMyVideos() as AppResult.Success).data

            assertEquals("/content/api/v1/videos/me", server.takeRequest().url.encodedPath)
            assertEquals("11111111-1111-1111-1111-111111111111", videos.mine.single().id)
            assertEquals("abc", videos.mine.single().videoId)
            assertTrue(videos.mine.single().isPublic)
            assertEquals("Minh", videos.shared.single().sharerName)
            assertEquals(3, videos.shared.single().shareCount)
        }

    @Test
    fun `sharing sends the name, stopping does not`() =
        runTest {
            respond("""{"video":{},"duplicate":{"count":2,"firstBy":"Minh"}}""")
            respond("""{"video":{},"duplicate":null}""")

            val shared = repository.setVideoPublic("row", isPublic = true, sharerName = " Lan ")
            val stopped = repository.setVideoPublic("row", isPublic = false, sharerName = "Lan")

            val request = server.takeRequest()
            assertEquals("PATCH", request.method)
            assertEquals("/content/api/v1/videos/me/row", request.url.encodedPath)
            assertEquals("""{"isPublic":true,"displayName":"Lan"}""", request.body!!.utf8())
            assertEquals("""{"isPublic":false}""", server.takeRequest().body!!.utf8())
            assertEquals("Minh", (shared as AppResult.Success).data?.firstBy)
            assertEquals(null, (stopped as AppResult.Success).data)
        }

    @Test
    fun `removing accepts an empty answer and reports a missing row`() =
        runTest {
            server.enqueue(MockResponse.Builder().code(204).build())
            respond("""{"code":"watched_video_not_found","status":404}""", code = 404)

            assertTrue(repository.removeMyVideo("row") is AppResult.Success)
            assertEquals("DELETE", server.takeRequest().method)
            assertEquals(
                AppResult.Failure(AppError.Server("WATCHED_VIDEO_NOT_FOUND", 404)),
                repository.removeMyVideo("row"),
            )
        }

    @Test
    fun `path maps its steps and only the path track of the state is touched`() =
        runTest {
            respond(
                """{"track":"medium","tracks":{"easy":3,"medium":2,"hard":0},"videos":[
                   {"videoId":"abc","title":"Coffee","duration":245,"cefr":"B1","track":"medium",
                    "levelSource":"estimate","topic":"daily","topicTitle":"Daily life"},
                   {"videoId":"def","levelSource":"subtitles"}]}""",
            )
            respond("""{"readerSettings":{"fontSize":"s"},"listenMode":"flow","pathTrack":""}""")
            respond("""{"readerSettings":null,"listenMode":"","pathTrack":"hard"}""")

            val path =
                (repository.getLearningPath(VideoTrack.MEDIUM) as AppResult.Success).data
            assertEquals("medium", server.takeRequest().url.queryParameter("track"))
            assertEquals(listOf(true, false), path.steps.map { it.isLevelEstimated })
            assertEquals("Daily life", path.steps[0].topicTitle)
            assertEquals(3, path.trackCounts[VideoTrack.EASY])

            assertEquals(AppResult.Success(null), repository.getPathTrack())
            server.takeRequest()
            repository.savePathTrack(VideoTrack.HARD)
            assertEquals("""{"pathTrack":"hard"}""", server.takeRequest().body!!.utf8())
        }

    @Test
    fun `a phrase is looked up at the AI level, no entry means no meaning`() =
        runTest {
            respond(
                """{"gloss":{"look forward to":{"meaning":"mong chờ","ipa":"","partOfSpeech":"",
                   "example":"","exampleTranslation":"","definition":"To await eagerly.",
                   "source":"ai","officialWordId":null}},"missing":[],"level":"ai"}""",
            )
            respond("""{"gloss":{},"missing":["x y"],"level":"ai"}""")

            val info = (repository.getPhraseInfo("look forward to") as AppResult.Success).data

            assertEquals(
                """{"words":["look forward to"],"level":"ai"}""",
                server.takeRequest().body!!.utf8(),
            )
            assertEquals("mong chờ", info.meaning)
            assertEquals("To await eagerly.", info.definitions.single().definition)
            assertEquals("", (repository.getPhraseInfo("x y") as AppResult.Success).data.meaning)
        }

    @Test
    fun `saved progress is announced, a failed save is not`() =
        runTest {
            val announced = mutableListOf<Int>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                repository.savedProgress.collect { announced += it.percent }
            }
            respond("{}", code = 500)
            respond("""{"videoId":"abc","position":60,"percent":20,"completed":false}""")

            repository.saveWatchProgress("abc", 60.0, 300.0)
            repository.saveWatchProgress("abc", 60.0, 300.0)

            assertEquals(listOf(20), announced)
        }
}

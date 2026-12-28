package com.toeicspace.android.feature.news.data

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.database.OfflineOwner
import com.toeicspace.android.core.model.AuthUser
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.feature.news.data.local.NewsLocalStore
import com.toeicspace.android.feature.news.data.remote.NewsApiService
import com.toeicspace.android.feature.news.data.repository.MAX_OPENED_ARTICLES
import com.toeicspace.android.feature.news.data.repository.NewsRepositoryImpl
import com.toeicspace.android.feature.news.domain.GuestReading
import com.toeicspace.android.feature.news.domain.LocalReaderMode
import com.toeicspace.android.feature.news.domain.NewsDictationRecord
import com.toeicspace.android.feature.news.domain.NewsFilter
import com.toeicspace.android.feature.news.domain.NewsProgress
import com.toeicspace.android.feature.news.domain.NewsReaderSettings
import com.toeicspace.android.feature.news.domain.NewsReadingMode
import com.toeicspace.android.feature.news.domain.NewsStage
import com.toeicspace.android.feature.news.domain.NewsTopic
import com.toeicspace.android.feature.news.domain.WordPartOfSpeech
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.InMemoryNewsDao
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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
import java.time.Instant

private class InMemoryNewsLocalStore : NewsLocalStore {
    val readings = mutableMapOf<String, GuestReading>()
    var mode: LocalReaderMode? = null

    override suspend fun guestReadings(): Map<String, GuestReading> = readings.toMap()

    override suspend fun saveGuestReading(reading: GuestReading) {
        readings[reading.slug] = reading
    }

    override suspend fun removeGuestReadings(slugs: Collection<String>) {
        slugs.forEach(readings::remove)
    }

    override suspend fun readerMode(): LocalReaderMode? = mode

    override suspend fun saveReaderMode(mode: LocalReaderMode) {
        this.mode = mode
    }
}

class NewsRepositoryImplTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    private val server = MockWebServer()
    private val localStore = InMemoryNewsLocalStore()
    private val newsDao = InMemoryNewsDao()
    private val minh = AuthUser("u2", "Minh", "minh@example.com", UserRole.User)
    private val session = FakeSessionRepository(isGuest = true)
    private var now = 1_000L
    private lateinit var repository: NewsRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val api =
            Retrofit
                .Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(NewsApiService::class.java)
        repository =
            NewsRepositoryImpl(
                api,
                localStore,
                newsDao,
                OfflineOwner(session),
                { now },
                json,
                baseUrl = "https://api.example.org/",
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
    fun `list request sends only the filters that are set`() =
        runTest {
            respond(LIST_JSON)

            repository.getArticles(
                NewsFilter(
                    search = "  work week ",
                    stage = NewsStage.C3,
                    topic = NewsTopic.BUSINESS,
                ),
                page = 2,
                pageSize = 10,
            )

            val url = server.takeRequest().url
            assertEquals("/content/api/v1/news/articles", url.encodedPath)
            assertEquals("work week", url.queryParameter("q"))
            assertEquals("c3", url.queryParameter("stage"))
            assertEquals("business", url.queryParameter("topic"))
            assertEquals("2", url.queryParameter("page"))
            assertEquals("10", url.queryParameter("pageSize"))
        }

    @Test
    fun `blank search and no filters are left out`() =
        runTest {
            respond(LIST_JSON)

            repository.getArticles(NewsFilter(search = "  "), page = 1)

            val url = server.takeRequest().url
            assertNull(url.queryParameter("q"))
            assertNull(url.queryParameter("stage"))
            assertNull(url.queryParameter("topic"))
            assertEquals("20", url.queryParameter("pageSize"))
        }

    @Test
    fun `list maps cards, resolves covers and knows when more pages exist`() =
        runTest {
            respond(LIST_JSON)

            val page =
                (
                    repository.getArticles(
                        NewsFilter(),
                        page = 1,
                        pageSize = 2,
                    ) as AppResult.Success
                ).data

            assertEquals(3, page.total)
            assertTrue(page.hasNextPage)
            assertEquals(1, page.doneCount)
            val (first, second) = page.items
            assertEquals(
                "https://api.example.org/content/api/v1/news/covers/abc.webp",
                first.coverUrl,
            )
            assertEquals(NewsStage.C3, first.stage)
            assertEquals(NewsTopic.BUSINESS, first.topic)
            assertEquals(Instant.parse("2026-11-01T08:00:00Z"), first.publishedAt)
            assertTrue(first.done)
            // No Vietnamese title: the English one stands in. Unknown keys do not break the card.
            assertEquals("Second", second.titleVi)
            assertNull(second.stage)
            assertNull(second.topic)
            assertNull(second.coverUrl)
            assertTrue(second.inProgress)
        }

    @Test
    fun `article detail maps paragraphs and vocabulary`() =
        runTest {
            respond(DETAIL_JSON)

            val article = (repository.getArticle("voa-1").last() as AppResult.Success).data.data

            assertEquals(
                "/content/api/v1/news/articles/voa-1",
                server.takeRequest().url.encodedPath,
            )
            assertEquals(1, article.paragraphs.size)
            val paragraph = article.paragraphs.single()
            assertEquals("Workers rest. They feel better.", paragraph.text)
            assertEquals("Công nhân nghỉ. Họ thấy khoẻ hơn.", paragraph.translation)
            assertEquals("productivity", article.vocabulary.single().word)
            assertEquals("https://cdn.example.org/x.webp", article.coverUrl)
        }

    @Test
    fun `an article opened before shows at once, then the server's answer`() =
        runTest {
            respond(DETAIL_JSON)
            repository.getArticle("voa-1").last()
            respond(DETAIL_JSON.replace("First", "First, corrected"))

            val loads =
                repository.getArticle("voa-1").toList().map { (it as AppResult.Success).data }

            assertEquals(listOf("First", "First, corrected"), loads.map { it.data.titleEn })
            assertEquals(listOf(true, false), loads.map { it.isRefreshing })
        }

    @Test
    fun `an article opened before is the same offline, marked stale`() =
        runTest {
            respond(DETAIL_JSON)
            val fresh = repository.getArticle("voa-1").last() as AppResult.Success
            server.close()

            val saved = repository.getArticle("voa-1").last() as AppResult.Success

            assertEquals(fresh.data.data, saved.data.data)
            assertEquals(AppError.ServerUnreachable, saved.data.staleError)
        }

    @Test
    fun `an unpublished article loses its copy`() =
        runTest {
            respond(DETAIL_JSON)
            repository.getArticle("voa-1").last()
            respond("""{"code":"news_article_not_found","status":404}""", code = 404)

            val result = repository.getArticle("voa-1").last()

            assertTrue(result is AppResult.Failure)
            assertTrue(newsDao.articles.isEmpty())
        }

    @Test
    fun `another account never sees what the last one read`() =
        runTest {
            respond(DETAIL_JSON)
            repository.getArticle("voa-1").last()
            server.close()
            assertEquals(1, repository.openedArticles(NewsFilter()).size)

            session.signIn(minh)

            assertTrue(repository.openedArticles(NewsFilter()).isEmpty())
            assertEquals(
                listOf(AppResult.Failure(AppError.ServerUnreachable)),
                repository.getArticle("voa-1").toList(),
            )
        }

    @Test
    fun `opened articles come last opened first and follow the filter`() =
        runTest {
            listOf("voa-1", "voa-2").forEach { slug ->
                now += 1
                respond(DETAIL_JSON.replace("voa-1", slug))
                repository.getArticle(slug).last()
            }
            server.close()
            now += 1
            repository.getArticle("voa-1").last()

            val opened = repository.openedArticles(NewsFilter(topic = NewsTopic.TRAVEL))

            assertEquals(listOf("voa-1", "voa-2"), opened.map { it.slug })
            assertEquals(NewsStage.C2, opened.first().stage)
            assertEquals(2, repository.openedArticles(NewsFilter(search = "thứ NHẤT")).size)
            assertTrue(repository.openedArticles(NewsFilter(stage = NewsStage.C5)).isEmpty())
        }

    @Test
    fun `only the articles opened last are kept`() =
        runTest {
            repeat(MAX_OPENED_ARTICLES + 1) { index ->
                now += 1
                respond(DETAIL_JSON.replace("voa-1", "opened-$index"))
                repository.getArticle("opened-$index").last()
            }

            assertEquals(MAX_OPENED_ARTICLES, newsDao.articles.size)
            assertTrue(newsDao.articles.none { it.slug == "opened-0" })
        }

    @Test
    fun `unknown article is a 404 server error`() =
        runTest {
            respond("""{"code":"news_article_not_found","status":404}""", code = 404)

            val result = repository.getArticle("missing").last()

            val error = (result as AppResult.Failure).error as AppError.Server
            assertEquals(404, error.status)
            assertEquals("NEWS_ARTICLE_NOT_FOUND", error.code)
        }

    @Test
    fun `lookup posts the word with its sentence and maps the part of speech`() =
        runTest {
            respond(
                """{"text":"workers","kind":"word","headword":"worker","phonetic":"/ˈwɜːkər/",
                   "partOfSpeech":"Noun","meaningVi":"công nhân","sources":{},"complete":true,"aiUsed":false}""",
            )

            val lookup =
                (
                    repository.lookupWord(
                        " workers ",
                        "Workers rest.",
                    ) as AppResult.Success
                ).data

            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/content/api/v1/news/lookup", request.url.encodedPath)
            val body = json.parseToJsonElement(request.body!!.utf8()).jsonObject
            assertEquals("workers", body["text"]!!.jsonPrimitive.content)
            assertEquals("Workers rest.", body["context"]!!.jsonPrimitive.content)
            assertEquals("worker", lookup.headword)
            assertEquals(WordPartOfSpeech.NOUN, lookup.partOfSpeech)
            assertEquals("công nhân", lookup.meaningVi)
            assertTrue(lookup.hasMeaning)
        }

    @Test
    fun `open and complete hit the reading endpoints and feed known progress`() =
        runTest {
            respond(STATE_JSON)
            respond(STATE_JSON.replace("\"done\":false", "\"done\":true"))

            val opened = (repository.openArticle("voa-1") as AppResult.Success).data
            repository.completeArticle("voa-1")

            assertEquals(
                "/content/api/v1/news/articles/voa-1/open",
                server.takeRequest().url.encodedPath,
            )
            assertEquals(
                "/content/api/v1/news/articles/voa-1/complete",
                server.takeRequest().url.encodedPath,
            )
            assertEquals("english", opened.settings?.mode)
            assertEquals(14, opened.settings?.fontSize)
            assertEquals(Instant.parse("2026-11-10T10:00:00Z"), opened.settingsUpdatedAt)
            assertEquals(
                NewsProgress(done = true, readingSeconds = 42),
                repository.knownProgress()["voa-1"],
            )
        }

    @Test
    fun `state update sends the clock and the whole settings object`() =
        runTest {
            respond(STATE_JSON)

            repository.updateReadingState(
                "voa-1",
                readingSeconds = 90,
                settings = NewsReaderSettings(mode = "bilingual", fontSize = 18, palette = "sea"),
            )

            val request = server.takeRequest()
            assertEquals("PUT", request.method)
            assertEquals("/content/api/v1/news/articles/voa-1/state", request.url.encodedPath)
            val body = json.parseToJsonElement(request.body!!.utf8()).jsonObject
            assertEquals(90, body["readingSeconds"]!!.jsonPrimitive.int)
            val settings = body["settings"]!!.jsonObject
            assertEquals("bilingual", settings["mode"]!!.jsonPrimitive.content)
            assertEquals(18, settings["fontSize"]!!.jsonPrimitive.int)
            assertEquals("sea", settings["palette"]!!.jsonPrimitive.content)
            // Unset values are left out, not sent as null.
            assertFalse("layout" in settings)
        }

    @Test
    fun `clock only update leaves the settings out`() =
        runTest {
            respond(STATE_JSON)

            repository.updateReadingState("voa-1", readingSeconds = 30, settings = null)

            val body = json.parseToJsonElement(server.takeRequest().body!!.utf8()).jsonObject
            assertFalse("settings" in body)
        }

    @Test
    fun `guest reading keeps the larger clock and the completion`() =
        runTest {
            repository.recordGuestReading("voa-1", readingSeconds = 120, completed = true)
            now = 2_000L
            repository.recordGuestReading("voa-1", readingSeconds = 60, completed = false)

            val stored = localStore.readings.getValue("voa-1")
            assertEquals(120, stored.readingSeconds)
            assertTrue(stored.completed)
            assertEquals(2_000L, stored.updatedAtMillis)
            assertEquals(
                NewsProgress(done = true, readingSeconds = 120),
                repository.knownProgress()["voa-1"],
            )
        }

    @Test
    fun `merge sends guest progress then forgets it`() =
        runTest {
            localStore.readings["voa-1"] =
                GuestReading("voa-1", 75, completed = true, updatedAtMillis = 1_700_000_000_000)
            respond("""{"merged":1,"skipped":0}""")

            val result = (repository.mergeGuestReadings() as AppResult.Success).data

            val request = server.takeRequest()
            assertEquals("/content/api/v1/news/me/merge", request.url.encodedPath)
            val item =
                json
                    .parseToJsonElement(request.body!!.utf8())
                    .jsonObject["items"]!!
                    .jsonArray
                    .single()
                    .jsonObject
            assertEquals("voa-1", item["slug"]!!.jsonPrimitive.content)
            assertEquals(75, item["readingSeconds"]!!.jsonPrimitive.int)
            assertEquals("true", item["completed"]!!.jsonPrimitive.content)
            assertEquals("2023-11-14T22:13:20Z", item["updatedAt"]!!.jsonPrimitive.content)
            assertEquals(1, result?.merged)
            assertTrue(localStore.readings.isEmpty())
        }

    @Test
    fun `dictation attempt is posted and its grade mapped`() =
        runTest {
            respond(
                """{"correct":false,"words":[{"text":"Workers","ok":true},{"text":"rest.","ok":false}],
                "correctCount":1,"total":2,"extra":1,"recorded":true}""",
            )

            val result =
                repository.checkDictation(
                    "voa-1",
                    "p1s1",
                    "workers rust",
                    revealed = false,
                )

            val request = server.takeRequest()
            assertEquals("/content/api/v1/news/articles/voa-1/dictation", request.url.encodedPath)
            val body = json.parseToJsonElement(request.body!!.utf8()).jsonObject
            assertEquals("p1s1", body["sentenceId"]!!.jsonPrimitive.content)
            assertEquals("workers rust", body["text"]!!.jsonPrimitive.content)
            assertEquals("false", body["revealed"]!!.jsonPrimitive.content)
            val grade = (result as AppResult.Success).data
            assertFalse(grade.correct)
            assertEquals(listOf(true, false), grade.words.map { it.correct })
            assertEquals(1, grade.extra)
            assertTrue(grade.recorded)
        }

    @Test
    fun `rate limited attempt keeps its status`() =
        runTest {
            respond("""{"code":"rate_limited","status":429}""", code = 429)

            val result = repository.checkDictation("voa-1", "p1s1", "a", revealed = false)

            val error = (result as AppResult.Failure).error as AppError.Server
            assertEquals(429, error.status)
        }

    @Test
    fun `saved dictation comes back with its grade and reset sends no entries`() =
        runTest {
            respond(
                """{"slug":"voa-1","dictation":{"p1s1":{"passed":true,"unaided":false,
                "revealed":true,"attempts":3,"input":"workers rest","result":{"correct":true,
                "words":[],"correctCount":2,"total":2,"extra":0,"recorded":true}}}}""",
            )
            respond("""{"slug":"voa-1","dictation":{}}""")

            val opened = (repository.openArticle("voa-1") as AppResult.Success).data
            val record = opened.dictation.getValue("p1s1")
            assertEquals(3, record.attempts)
            assertEquals(true, record.grade?.correct)
            server.takeRequest()

            repository.saveDictation("voa-1", emptyMap(), reset = true)

            val body = server.takeRequest().body!!.utf8()
            assertEquals("""{"resetDictation":true}""", body)
        }

    @Test
    fun `guest reading time and dictation do not erase each other, and both are merged`() =
        runTest {
            val record =
                NewsDictationRecord(passed = true, unaided = true, attempts = 2, input = "x")
            repository.recordGuestReading("voa-1", readingSeconds = 40, completed = false)
            repository.saveGuestDictation("voa-1", mapOf("p1s1" to record))
            repository.recordGuestReading("voa-1", readingSeconds = 50, completed = true)

            assertEquals(mapOf("p1s1" to record), repository.guestDictation("voa-1"))
            assertEquals(50, localStore.readings.getValue("voa-1").readingSeconds)

            respond("""{"merged":1,"skipped":0}""")
            repository.mergeGuestReadings()

            val item =
                json
                    .parseToJsonElement(server.takeRequest().body!!.utf8())
                    .jsonObject["items"]!!
                    .jsonArray
                    .single()
                    .jsonObject
            val entry = item["dictation"]!!.jsonObject["p1s1"]!!.jsonObject
            assertEquals("true", entry["passed"]!!.jsonPrimitive.content)
            assertEquals("false", entry["revealed"]!!.jsonPrimitive.content)
            assertEquals(2, entry["attempts"]!!.jsonPrimitive.int)
        }

    @Test
    fun `speech url is encoded and refused past the server limit`() {
        assertEquals(
            "https://api.example.org/content/api/v1/speech?text=Rest+%26+work%3F",
            repository.speechUrl("Rest  & work?"),
        )
        assertNull(repository.speechUrl("a".repeat(201)))
    }

    @Test
    fun `nothing to merge sends nothing`() =
        runTest {
            val result = repository.mergeGuestReadings()

            assertEquals(AppResult.Success(null), result)
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `failed merge keeps guest progress for the next try`() =
        runTest {
            localStore.readings["voa-1"] =
                GuestReading("voa-1", 10, completed = false, updatedAtMillis = 5)
            respond("{}", code = 503)

            val result = repository.mergeGuestReadings()

            assertTrue(result is AppResult.Failure)
            assertEquals(1, localStore.readings.size)
        }

    @Test
    fun `reader mode is stamped with the clock`() =
        runTest {
            now = 42L
            repository.setLocalReaderMode(NewsReadingMode.VIETNAMESE)

            assertEquals(
                LocalReaderMode(NewsReadingMode.VIETNAMESE, 42L),
                repository.localReaderMode(),
            )
        }

    private companion object {
        val LIST_JSON =
            """
            {"items":[
              {"slug":"voa-1","titleEn":"First","titleVi":"Thứ nhất","sourceName":"VOA",
               "publishedAt":"2026-11-01T08:00:00Z","stage":"c3","topic":"business","minutes":3,
               "wordCount":400,"coverUrl":"/content/api/v1/news/covers/abc.webp","coverAlt":"alt",
               "featured":true,"done":true,"readingSeconds":200},
              {"slug":"voa-2","titleEn":"Second","titleVi":"","sourceName":"VOA","publishedAt":null,
               "stage":"c9","topic":"sports","minutes":5,"wordCount":800,"coverUrl":null,
               "featured":false,"done":false,"readingSeconds":45}
            ],"total":3,"page":1,"pageSize":2,"facets":{"stage":{"c3":1},"topic":{"business":1}},
            "doneCount":1,"readingCount":1}
            """.trimIndent()

        val DETAIL_JSON =
            """
            {"slug":"voa-1","titleEn":"First","titleVi":"Thứ nhất","summaryVi":"Tóm tắt","stage":"c2",
             "topic":"travel","minutes":2,"wordCount":300,"sourceName":"VOA","sourceUrl":"https://voa",
             "license":"public_domain","attribution":"VOA","coverUrl":"https://cdn.example.org/x.webp",
             "paragraphs":[{"id":"p1","sentences":[
               {"id":"p1s1","text":"Workers rest.","translation":"Công nhân nghỉ."},
               {"id":"p1s2","text":"They feel better.","translation":"Họ thấy khoẻ hơn."}]},
               {"id":"p2","sentences":[]}],
             "vocabulary":[{"word":"productivity","ipa":"/x/","partOfSpeech":"n","meaning":"năng suất","level":"medium"}]}
            """.trimIndent()

        val STATE_JSON =
            """
            {"slug":"voa-1","done":false,"openedAt":"2026-11-10T09:00:00Z","readingSeconds":42,
             "knownWords":[],"notes":"","dictation":{},"dictationTotal":3,
             "settings":{"mode":"english","fontSize":14,"palette":"sea"},
             "settingsUpdatedAt":"2026-11-10T10:00:00Z","updatedAt":"2026-11-10T10:00:00Z"}
            """.trimIndent()
    }
}

package com.toeicspace.android.feature.grammar.data

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.grammar.data.remote.GrammarCommentApiService
import com.toeicspace.android.feature.grammar.data.repository.GrammarCommentRepositoryImpl
import com.toeicspace.android.feature.grammar.domain.CommentLike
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
import java.time.Instant

private const val PATH = "/content/api/v1/grammar/comments"

class GrammarCommentRepositoryImplTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    private val server = MockWebServer()
    private lateinit var repository: GrammarCommentRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val api =
            Retrofit
                .Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(GrammarCommentApiService::class.java)
        repository = GrammarCommentRepositoryImpl(api, json)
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
    fun `a page is asked for by topic and position, and read with its replies`() =
        runTest {
            respond(
                """
                {"items":[{"id":"41","parentId":null,"content":"Hỏi","createdAt":
                "2026-12-24T03:00:00.1234567Z","likes":2,"liked":true,"replyCount":4,
                "author":{"id":"u1","name":"Lan"},"mine":true,"replies":[{"id":"42",
                "parentId":"41","content":"Đáp","createdAt":"2026-12-24T03:05:00Z","likes":0,
                "liked":false,"replyCount":0,"author":{"id":"u2","name":"Anh"},"mine":false,
                "replies":null}]}],"next":"41","total":30}
                """.trimIndent(),
            )

            val page = repository.getComments(topic = 4, before = 60).data()

            val url = server.takeRequest().url
            assertEquals(PATH, url.encodedPath)
            assertEquals("topic-04:document", url.queryParameter("target"))
            assertEquals("60", url.queryParameter("before"))
            assertEquals(41L, page.next)
            assertEquals(30, page.total)
            val comment = page.items.single()
            assertEquals(41L, comment.id)
            assertEquals("Lan", comment.authorName)
            assertEquals(Instant.parse("2026-12-24T03:00:00.123456700Z"), comment.createdAt)
            assertTrue(comment.isMine && comment.isLiked)
            assertEquals(41L, comment.replies.single().parentId)
            assertEquals(3, comment.hiddenReplies)
        }

    @Test
    fun `the first page has no position and the last one no next`() =
        runTest {
            respond("""{"items":[],"next":null,"total":0}""")

            val page = repository.getComments(topic = 12).data()

            assertNull(server.takeRequest().url.queryParameter("before"))
            assertNull(page.next)
        }

    @Test
    fun `a reply is sent with its comment as a number`() =
        runTest {
            respond("""{"id":"43","parentId":"41","content":"Đáp","replies":[]}""", code = 201)

            val reply = repository.addComment(4, "Đáp", parentId = 41, authorName = "Lan").data()

            assertEquals(
                """{"target":"topic-04:document","content":"Đáp","parentId":41,"authorName":"Lan"}""",
                server.takeRequest().body?.utf8(),
            )
            assertEquals(41L, reply.parentId)
        }

    @Test
    fun `replies, hearts and deleting use the id of the comment`() =
        runTest {
            respond("[]")
            respond("""{"id":"41","liked":false,"likes":1}""")
            respond("""{"id":"41","deleted":true}""")

            assertTrue(repository.getReplies(41).data().isEmpty())
            assertEquals(CommentLike(false, 1), repository.setLike(41, liked = false).data())
            repository.deleteComment(41).data()

            assertEquals("$PATH/41/replies", server.takeRequest().url.encodedPath)
            val like = server.takeRequest()
            assertEquals("$PATH/41/like", like.url.encodedPath)
            assertEquals("""{"liked":false}""", like.body?.utf8())
            val delete = server.takeRequest()
            assertEquals("DELETE $PATH/41", "${delete.method} ${delete.url.encodedPath}")
        }

    @Test
    fun `sending too fast keeps its code`() =
        runTest {
            respond("""{"status":400,"code":"validation_error","detail":"…"}""", code = 400)

            val result = repository.addComment(4, "Hỏi", parentId = null, authorName = "Lan")

            assertEquals(
                AppError.Server("VALIDATION_ERROR", 400),
                (result as AppResult.Failure).error,
            )
        }
}

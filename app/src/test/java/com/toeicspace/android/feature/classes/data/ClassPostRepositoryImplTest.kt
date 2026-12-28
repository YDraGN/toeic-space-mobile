package com.toeicspace.android.feature.classes.data

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.classes.data.remote.ClassPostApiService
import com.toeicspace.android.feature.classes.data.remote.ClassPostUploadApiService
import com.toeicspace.android.feature.classes.data.repository.ClassPostRepositoryImpl
import com.toeicspace.android.feature.classes.domain.PickedFile
import com.toeicspace.android.feature.classes.domain.PostChange
import com.toeicspace.android.feature.classes.domain.PostType
import com.toeicspace.android.feature.classes.presentation.posts.isFeedClosed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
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
import java.io.InputStream

@OptIn(ExperimentalCoroutinesApi::class)
class ClassPostRepositoryImplTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    private val server = MockWebServer()
    private val reader =
        object : AssignmentFileReader {
            override fun describe(uri: String): PickedFile? = null

            override fun open(uri: String): InputStream = "abc".byteInputStream()
        }
    private lateinit var repository: ClassPostRepositoryImpl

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
            ClassPostRepositoryImpl(
                retrofit.create(ClassPostApiService::class.java),
                retrofit.create(ClassPostUploadApiService::class.java),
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
    fun `a page maps posts and leaves out a kind this version does not know`() =
        runTest {
            respond(
                """{"items":[$POST_JSON,
                {"id":"p2","classId":"c1","postType":"Assignment","authorName":"System",
                "content":"","createdAt":"2026-12-01T00:00:00Z","referenceId":"a1",
                "resource":{"kind":"Exam","dueAt":"2026-12-09T00:00:00Z"}},
                {"id":"p3","classId":"c1","postType":"Poll","createdAt":"2026-12-01T00:00:00Z"}],
                "page":1,"pageSize":20,"totalCount":21}""",
            )

            val page = repository.getPosts("c1", 1).data()

            assertEquals("$BASE?page=1&pageSize=20", server.takeRequest().target)
            assertTrue(page.hasMore)
            val (discussion, assignment) = page.items
            assertEquals(PostType.DISCUSSION, discussion.type)
            assertTrue(discussion.isEdited)
            assertTrue(discussion.isOwnedBy("u1"))
            assertFalse(discussion.isOwnedBy("u2"))
            assertEquals("de.pdf", discussion.attachments.single().name)
            assertEquals("a1", assignment.assignmentId)
            assertNull(assignment.authorName)
            assertFalse(assignment.isOwnedBy(null))
        }

    @Test
    fun `a new post is a discussion without an empty title`() =
        runTest {
            respond("""{"id":"p9"}""", code = 201)
            val changes = mutableListOf<PostChange>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                repository.changes.collect(changes::add)
            }

            repository.createPost("c1", "  ", " Chào lớp ", listOf("f1")).data()

            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals(
                """{"postType":"Discussion","content":"Chào lớp","attachmentIds":["f1"]}""",
                request.body?.utf8(),
            )
            assertEquals(listOf<PostChange>(PostChange.Created), changes)
        }

    @Test
    fun `a heart is told to every screen with the count of the server`() =
        runTest {
            respond("""{"postId":"p1","heartCount":7,"isHeartedByMe":false}""")
            val changes = mutableListOf<PostChange>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                repository.changes.collect(changes::add)
            }

            repository.setHeart("c1", "p1", hearted = false).data()

            val request = server.takeRequest()
            assertEquals("DELETE $BASE/p1/heart", "${request.method} ${request.target}")
            assertEquals(listOf<PostChange>(PostChange.Hearted("p1", 7, false)), changes)
        }

    @Test
    fun `an upload declares the type of its extension`() =
        runTest {
            respond("""{"id":"f1","fileName":"De.PDF","contentType":"x","sizeBytes":3}""")

            val file = repository.uploadFile("c1", PickedFile("u", "De.PDF", 3)) { }.data()

            val request = server.takeRequest()
            assertEquals("$BASE/uploads", request.target)
            assertTrue(
                request.body
                    ?.utf8()
                    .orEmpty()
                    .contains("Content-Type: application/pdf"),
            )
            assertEquals("f1", file.id)
        }

    @Test
    fun `a server without the feature is told apart from a missing post`() =
        runTest {
            respond("", code = 404)
            respond("""{"code":"post_not_found"}""", code = 404)
            val changes = mutableListOf<PostChange>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                repository.changes.collect(changes::add)
            }

            val closed = repository.getPosts("c1", 1) as AppResult.Failure
            val missing = repository.getPost("c1", "p1") as AppResult.Failure

            assertTrue(closed.error.isFeedClosed)
            assertFalse(missing.error.isFeedClosed)
            assertEquals(404, (missing.error as AppError.Server).status)
            assertEquals(listOf<PostChange>(PostChange.Removed("p1")), changes)
        }

    private companion object {
        const val BASE = "/classroom/api/v1/classes/c1/posts"
        const val POST_JSON =
            """{"id":"p1","classId":"c1","postType":"Discussion","authorId":"u1",
            "authorName":"Minh Anh","title":" ","content":"Chào","createdAt":"2026-12-01T00:00:00Z",
            "updatedAt":"2026-12-01T00:05:00Z","isPinned":true,"allowReplies":true,"replyCount":1,
            "heartCount":2,"isHeartedByMe":true,
            "attachments":[{"id":"f1","fileName":"de.pdf","contentType":"application/pdf",
            "sizeBytes":10}]}"""
    }
}

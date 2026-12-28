package com.toeicspace.android.feature.notification.data

import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.notification.data.remote.NotificationApiService
import com.toeicspace.android.feature.notification.data.repository.NotificationRepositoryImpl
import com.toeicspace.android.feature.notification.domain.NotificationTarget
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

class NotificationRepositoryImplTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    private val server = MockWebServer()
    private lateinit var repository: NotificationRepositoryImpl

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
            NotificationRepositoryImpl(retrofit.create(NotificationApiService::class.java), json)
    }

    @After
    fun tearDown() = server.close()

    private fun respond(
        body: String = "",
        code: Int = 200,
    ) = server.enqueue(
        MockResponse
            .Builder()
            .code(code)
            .addHeader("Content-Type", "application/json")
            .body(body)
            .build(),
    )

    private suspend fun unread(count: Int) {
        respond("""{"count":$count}""")
        repository.refreshUnreadCount()
    }

    @Test
    fun `a page maps its notifications and drops a title repeated in the body`() =
        runTest {
            respond(PAGE_JSON)

            val page = (repository.getNotifications(false, 2) as AppResult.Success).data

            assertEquals("$BASE?pageIndex=2&pageSize=20", server.takeRequest().target)
            assertTrue(page.hasNextPage)
            val (grade, reminder, broken) = page.items
            assertEquals("Luyện Part 5", grade.body)
            assertEquals(NotificationTarget.Assignment("c1", "a1"), grade.target)
            assertEquals(Instant.parse("2026-12-20T01:02:03.1234567Z"), grade.createdAt)
            assertEquals("", reminder.body)
            assertTrue(reminder.isRead)
            assertEquals("Bài tập mới nhất", broken.body)
            assertNull(broken.createdAt)
        }

    @Test
    fun `unread only is asked of the server`() =
        runTest {
            respond("""{"items":[]}""")

            repository.getNotifications(unreadOnly = true, page = 1)

            assertEquals(
                "$BASE?isRead=false&pageIndex=1&pageSize=20",
                server.takeRequest().target,
            )
        }

    @Test
    fun `the bell follows what is read`() =
        runTest {
            unread(3)
            assertEquals(3, repository.unreadCount.value)
            server.takeRequest()

            respond(code = 204)
            assertTrue(repository.markRead("n1") is AppResult.Success)
            val request = server.takeRequest()
            assertEquals("PATCH $BASE/n1/read", "${request.method} ${request.target}")
            assertEquals(2, repository.unreadCount.value)

            respond(code = 404)
            assertTrue(repository.markRead("gone") is AppResult.Failure)
            assertEquals(2, repository.unreadCount.value)

            respond(code = 204)
            repository.markAllRead()
            assertEquals(0, repository.unreadCount.value)
        }

    @Test
    fun `a failed count keeps the last one`() =
        runTest {
            unread(3)
            respond(code = 503)
            repository.refreshUnreadCount()

            assertEquals(3, repository.unreadCount.value)
        }

    private companion object {
        const val BASE = "/notification/api/v1/notifications"
        const val PAGE_JSON =
            """{"pageIndex":2,"pageSize":20,"totalCount":43,"totalPages":3,"hasNextPage":true,
            "items":[
            {"id":"n1","title":"Đã có điểm","body":"Đã có điểm. Luyện Part 5",
            "type":"GradePublished","source":"Classroom","relatedEntityId":"c1",
            "navigationPath":"/my-classes/c1?assignmentId=a1",
            "createdAt":"2026-12-20T01:02:03.1234567Z","readAt":null,"isRead":false},
            {"id":"n2","title":"Lớp học đã bắt đầu","body":"Lớp học đã bắt đầu",
            "type":"ClassStarted","relatedEntityId":null,"createdAt":"2026-12-19T00:00:00Z",
            "isRead":true},
            {"id":"n3","title":"Bài tập mới","body":"Bài tập mới nhất","type":"New",
            "createdAt":"soon"}]}"""
    }
}

package com.toeicspace.android.testing

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.notification.domain.AppNotification
import com.toeicspace.android.feature.notification.domain.NotificationPage
import com.toeicspace.android.feature.notification.domain.NotificationRepository
import com.toeicspace.android.feature.notification.domain.NotificationTopic
import kotlinx.coroutines.flow.MutableStateFlow

/** Pages [all] the way the server does, so reading and new arrivals shift later pages. */
class FakeNotificationRepository(
    var all: List<AppNotification> = emptyList(),
) : NotificationRepository {
    var error: AppError? = null
    var serverUnread = 0
    val requestedPages = mutableListOf<Int>()
    val markedRead = mutableListOf<String>()

    override val unreadCount = MutableStateFlow(0)

    override suspend fun refreshUnreadCount() {
        unreadCount.value = serverUnread
    }

    override fun clearUnreadCount() {
        unreadCount.value = 0
    }

    override suspend fun getNotifications(
        unreadOnly: Boolean,
        page: Int,
    ): AppResult<NotificationPage> {
        requestedPages += page
        error?.let { return AppResult.Failure(it) }
        val matching = all.filter { !unreadOnly || !it.isRead }
        val size = NotificationRepository.PAGE_SIZE
        return AppResult.Success(
            NotificationPage(
                items = matching.drop((page - 1) * size).take(size),
                hasNextPage = page * size < matching.size,
            ),
        )
    }

    override suspend fun markRead(id: String): AppResult<Unit> {
        error?.let { return AppResult.Failure(it) }
        markedRead += id
        all = all.map { if (it.id == id) it.copy(isRead = true) else it }
        return AppResult.Success(Unit)
    }

    override suspend fun markAllRead(): AppResult<Unit> {
        error?.let { return AppResult.Failure(it) }
        all = all.map { it.copy(isRead = true) }
        return AppResult.Success(Unit)
    }
}

fun testNotification(
    id: String,
    isRead: Boolean = false,
) = AppNotification(
    id = id,
    title = "Title $id",
    body = "",
    topic = NotificationTopic.OTHER,
    createdAt = null,
    isRead = isRead,
    target = null,
)

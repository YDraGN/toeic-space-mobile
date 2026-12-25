package com.toeicspace.android.feature.notification.domain

import com.toeicspace.android.core.common.AppResult
import kotlinx.coroutines.flow.StateFlow

interface NotificationRepository {
    /** For the bell. Follows what is read here; [refreshUnreadCount] picks up new ones. */
    val unreadCount: StateFlow<Int>

    /** Keeps the last known count when it fails: the bell is not worth an error message. */
    suspend fun refreshUnreadCount()

    /** The account changed, and the count belongs to the previous one. */
    fun clearUnreadCount()

    /** Newest first; [page] starts at 1 and holds [PAGE_SIZE] items. */
    suspend fun getNotifications(
        unreadOnly: Boolean,
        page: Int,
    ): AppResult<NotificationPage>

    suspend fun markRead(id: String): AppResult<Unit>

    suspend fun markAllRead(): AppResult<Unit>

    companion object {
        const val PAGE_SIZE = 20
    }
}

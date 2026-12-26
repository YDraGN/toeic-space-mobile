package com.toeicspace.android.feature.notification.data.repository

import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.network.safeApiCall
import com.toeicspace.android.feature.notification.data.remote.NotificationApiService
import com.toeicspace.android.feature.notification.data.remote.toDomain
import com.toeicspace.android.feature.notification.domain.NotificationPage
import com.toeicspace.android.feature.notification.domain.NotificationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json
import javax.inject.Inject

internal class NotificationRepositoryImpl
    @Inject
    constructor(
        private val api: NotificationApiService,
        private val json: Json,
    ) : NotificationRepository {
        private val _unreadCount = MutableStateFlow(0)
        override val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

        override suspend fun refreshUnreadCount() {
            val result = safeApiCall(json) { api.getUnreadCount() }
            if (result is AppResult.Success) {
                _unreadCount.value = result.data.count.coerceAtLeast(0)
            }
        }

        override fun clearUnreadCount() {
            _unreadCount.value = 0
        }

        override suspend fun getNotifications(
            unreadOnly: Boolean,
            page: Int,
        ): AppResult<NotificationPage> =
            safeApiCall(json) {
                api.getNotifications(
                    isRead = if (unreadOnly) false else null,
                    pageIndex = page,
                    pageSize = NotificationRepository.PAGE_SIZE,
                )
            }.map { it.toDomain() }

        override suspend fun markRead(id: String): AppResult<Unit> =
            safeApiCall(json) { api.markRead(id) }.also { result ->
                if (result is AppResult.Success) _unreadCount.update { (it - 1).coerceAtLeast(0) }
            }

        override suspend fun markAllRead(): AppResult<Unit> =
            safeApiCall(json) { api.markAllRead() }.also { result ->
                if (result is AppResult.Success) clearUnreadCount()
            }
    }

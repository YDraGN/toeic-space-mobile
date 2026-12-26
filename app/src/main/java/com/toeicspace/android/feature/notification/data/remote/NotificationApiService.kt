package com.toeicspace.android.feature.notification.data.remote

import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Path
import retrofit2.http.Query

internal interface NotificationApiService {
    /** Null [isRead] lists everything. */
    @GET(BASE)
    suspend fun getNotifications(
        @Query("isRead") isRead: Boolean?,
        @Query("pageIndex") pageIndex: Int,
        @Query("pageSize") pageSize: Int,
    ): NotificationPageDto

    @GET("$BASE/unread-count")
    suspend fun getUnreadCount(): UnreadCountDto

    @PATCH("$BASE/{id}/read")
    suspend fun markRead(
        @Path("id") id: String,
    )

    @PATCH("$BASE/read-all")
    suspend fun markAllRead()

    private companion object {
        const val BASE = "notification/api/v1/notifications"
    }
}

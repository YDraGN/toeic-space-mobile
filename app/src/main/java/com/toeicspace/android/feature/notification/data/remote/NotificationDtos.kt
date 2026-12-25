package com.toeicspace.android.feature.notification.data.remote

import com.toeicspace.android.feature.notification.domain.AppNotification
import com.toeicspace.android.feature.notification.domain.NotificationPage
import com.toeicspace.android.feature.notification.domain.notificationTarget
import com.toeicspace.android.feature.notification.domain.notificationTopic
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.format.DateTimeParseException

@Serializable
internal data class NotificationPageDto(
    val items: List<NotificationDto> = emptyList(),
    val hasNextPage: Boolean = false,
)

@Serializable
internal data class NotificationDto(
    val id: String,
    val title: String = "",
    val body: String = "",
    val type: String = "",
    val relatedEntityId: String? = null,
    val navigationPath: String? = null,
    val createdAt: String? = null,
    val isRead: Boolean = false,
)

@Serializable
internal data class UnreadCountDto(
    val count: Int = 0,
)

internal fun NotificationPageDto.toDomain() =
    NotificationPage(items = items.map { it.toDomain() }, hasNextPage = hasNextPage)

/** Class activity is sent as "title" or "title. detail"; the title is already on its own line. */
private fun NotificationDto.bodyWithoutTitle(): String {
    val heading = title.trim()
    val text = body.trim()
    return if (text == heading) "" else text.removePrefix("$heading. ")
}

internal fun NotificationDto.toDomain() =
    AppNotification(
        id = id,
        title = title.trim(),
        body = bodyWithoutTitle(),
        topic = notificationTopic(type),
        createdAt =
            try {
                createdAt?.let(Instant::parse)
            } catch (_: DateTimeParseException) {
                null
            },
        isRead = isRead,
        target = notificationTarget(type, navigationPath, relatedEntityId),
    )

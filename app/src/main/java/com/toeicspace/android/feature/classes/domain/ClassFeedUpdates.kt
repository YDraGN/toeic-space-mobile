package com.toeicspace.android.feature.classes.domain

import kotlinx.coroutines.flow.Flow

/** Says that a class feed changed on the server. What changed is always read again through REST. */
interface ClassFeedUpdates {
    /**
     * Connected only while it is collected. It never fails: without a connection it is just silent
     * and the feed works as if there were no live updates.
     */
    fun watch(classId: String): Flow<FeedSignal>
}

sealed interface FeedSignal {
    /** Every change is heard from now on; those made before this were missed. */
    data object Joined : FeedSignal

    /** The server no longer lets this user into the class. */
    data object Denied : FeedSignal

    data class Changed(
        val event: FeedEvent,
        val postId: String,
    ) : FeedSignal
}

/** Named after the hub's messages. */
enum class FeedEvent(
    val target: String,
) {
    POST_CREATED("PostCreated"),
    POST_UPDATED("PostUpdated"),
    POST_DELETED("PostDeleted"),
    VISIBILITY_CHANGED("PostVisibilityChanged"),
    PINNED_CHANGED("PostPinnedChanged"),
    REPLY_PERMISSION_CHANGED("PostReplyPermissionChanged"),
    HEART_CHANGED("PostHeartChanged"),
    REPLY_CREATED("PostReplyCreated"),
    REPLY_UPDATED("PostReplyUpdated"),
    REPLY_DELETED("PostReplyDeleted"),
}

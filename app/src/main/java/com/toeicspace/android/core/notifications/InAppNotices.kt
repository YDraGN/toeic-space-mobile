package com.toeicspace.android.core.notifications

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class InAppNotice(
    val title: String,
    val body: String?,
)

/** Hands a message that arrives while the app is open to the page on screen. */
object InAppNotices {
    private val _notices =
        MutableSharedFlow<InAppNotice>(
            extraBufferCapacity = 1,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )
    val notices: SharedFlow<InAppNotice> = _notices.asSharedFlow()

    /** False when no page is showing, so the message belongs in the system's notification tray. */
    fun post(notice: InAppNotice): Boolean =
        _notices.subscriptionCount.value > 0 && _notices.tryEmit(notice)
}

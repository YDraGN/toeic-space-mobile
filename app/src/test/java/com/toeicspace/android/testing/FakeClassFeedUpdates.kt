package com.toeicspace.android.testing

import com.toeicspace.android.feature.classes.domain.ClassFeedUpdates
import com.toeicspace.android.feature.classes.domain.FeedEvent
import com.toeicspace.android.feature.classes.domain.FeedSignal
import kotlinx.coroutines.flow.MutableSharedFlow

class FakeClassFeedUpdates : ClassFeedUpdates {
    val signals = MutableSharedFlow<FeedSignal>(extraBufferCapacity = 64)

    override fun watch(classId: String) = signals

    fun send(
        event: FeedEvent,
        postId: String = "p1",
    ) {
        signals.tryEmit(FeedSignal.Changed(event, postId))
    }
}

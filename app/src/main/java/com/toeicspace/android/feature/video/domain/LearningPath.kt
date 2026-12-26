package com.toeicspace.android.feature.video.domain

/** One step of the listening path: a catalog video and the topic it comes from. */
data class PathStep(
    val video: CatalogVideo,
    val topicTitle: String,
    /** The level is guessed from the channel; it is graded again once the subtitles are known. */
    val isLevelEstimated: Boolean,
)

/** The listening path of one track, easy to hard. The server sends at most 300 steps. */
data class LearningPath(
    val track: VideoTrack,
    val steps: List<PathStep>,
    /** Every video of each track, which can be more than the steps sent. */
    val trackCounts: Map<VideoTrack, Int>,
)

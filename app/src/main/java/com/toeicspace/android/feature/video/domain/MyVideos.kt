package com.toeicspace.android.feature.video.domain

/** A video the learner opened, or one another learner shares. [id] names the list entry, not the video. */
data class WatchedVideo(
    val id: String,
    val videoId: String,
    val title: String,
    val durationSeconds: Int,
    val thumbnailUrl: String,
    val isPublic: Boolean,
    /** The first learner who shared the video. */
    val sharerName: String,
    /** How many learners share it. */
    val shareCount: Int,
)

/** `GET me`: the learner's own videos, last opened first, and the ones others share. */
data class MyVideos(
    val mine: List<WatchedVideo>,
    val shared: List<WatchedVideo>,
)

/** Others already share this video: the shared list keeps one card, under the first sharer's name. */
data class DuplicateShare(
    val count: Int,
    val firstBy: String,
)

private val YouTubeId = Regex("^[A-Za-z0-9_-]{11}$")
private val PathMarkers = listOf("embed", "shorts", "live", "v")

/**
 * The video id in a pasted YouTube link or bare id, null when there is none. Same link forms as the server
 * (`VideoLinks.ExtractVideoId`): checking here answers a wrong link at once, without using up the hourly quota.
 */
fun youTubeVideoId(link: String): String? {
    val raw = link.trim()
    if (YouTubeId.matches(raw)) return raw
    val path = raw.substringBefore('?').substringBefore('#')
    val fromQuery =
        raw
            .substringAfter('?', "")
            .split('&')
            .firstOrNull { it.startsWith("v=") }
            ?.removePrefix("v=")
            ?.substringBefore('#')
    val segments = path.split('/').filter { it.isNotEmpty() }
    val fromMarker =
        PathMarkers.firstNotNullOfOrNull { marker ->
            segments.indexOf(marker).takeIf { it >= 0 }?.let { segments.getOrNull(it + 1) }
        }
    val fromShortLink = segments.lastOrNull()?.takeIf { "youtu.be" in path }
    return (fromQuery ?: fromMarker ?: fromShortLink)?.takeIf { YouTubeId.matches(it) }
}

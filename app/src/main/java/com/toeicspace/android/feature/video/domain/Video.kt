package com.toeicspace.android.feature.video.domain

/** Listening track of a catalog video (`toeic-space-be/docs/video.md`): easy, medium, hard or not graded. */
enum class VideoTrack(
    val apiName: String,
) {
    EASY("easy"),
    MEDIUM("medium"),
    HARD("hard"),
    ;

    companion object {
        fun fromApi(value: String?): VideoTrack? =
            entries.firstOrNull { it.apiName.equals(value, ignoreCase = true) }
    }
}

/** A catalog card. [durationSeconds] is 0 when YouTube did not report it. */
data class CatalogVideo(
    val videoId: String,
    val title: String,
    val durationSeconds: Int,
    val channelTitle: String,
    val thumbnailUrl: String,
    /** CEFR band ("A2", "B1"…), empty when the level is not known. */
    val cefr: String,
    val track: VideoTrack?,
)

/** One topic row of the catalog with the videos loaded so far. */
data class CatalogTopic(
    val slug: String,
    val title: String,
    val videos: List<CatalogVideo>,
    val hasMore: Boolean,
    val nextOffset: Int,
    /** Video count per track, for the row header. */
    val trackCounts: Map<VideoTrack, Int> = emptyMap(),
) {
    val totalCount: Int get() = trackCounts.values.sum()
}

/** The next page of a topic row. */
data class CatalogTopicPage(
    val slug: String,
    val videos: List<CatalogVideo>,
    val hasMore: Boolean,
    val nextOffset: Int,
)

/** A subtitle language of a video: YouTube code ("en", "en-orig", "vi") and display name. */
data class SubtitleLanguage(
    val code: String,
    val name: String,
)

/** A video opened for watching (`POST resolve`), with the subtitle languages YouTube offers. */
data class OpenedVideo(
    val videoId: String,
    val title: String,
    val durationSeconds: Int,
    /** The original language, mapped by the server to a code that exists in the lists. */
    val language: String,
    val manual: List<SubtitleLanguage>,
    val auto: List<SubtitleLanguage>,
)

/** One subtitle line, in seconds from the start of the video. */
data class SubtitleCue(
    val start: Double,
    val duration: Double,
    val text: String,
) {
    val end: Double get() = start + duration
}

/** Cues per requested language code, all on the same time axis. */
data class VideoSubtitles(
    val videoId: String,
    val cues: Map<String, List<SubtitleCue>>,
    /** Requested codes the video does not have. */
    val unavailable: List<String>,
    /** Lower-case word → CEFR level or "TOEIC", for the words worth learning. */
    val levels: Map<String, String> = emptyMap(),
)

/** `GET subs`: either the subtitles or "still preparing, ask again in [retryAfterSeconds]". */
sealed interface SubtitleFetch {
    data class Ready(
        val subtitles: VideoSubtitles,
    ) : SubtitleFetch

    data class Processing(
        val retryAfterSeconds: Int,
    ) : SubtitleFetch
}

/** The learner's saved position in one video. */
data class WatchProgress(
    val videoId: String,
    val positionSeconds: Int,
    val durationSeconds: Int,
    val percent: Int,
    val completed: Boolean,
)

/** One sense of a word in the word card. */
data class WordSense(
    val partOfSpeech: String,
    val definition: String,
    val example: String,
)

/** Word card of a transcript word (`GET word-info?w=`). Strings are empty when unknown. */
data class VideoWordInfo(
    val word: String,
    val ipa: String,
    val partOfSpeech: String,
    /** Vietnamese meaning from the basic gloss. */
    val meaning: String,
    val example: String,
    val exampleTranslation: String,
    val definitions: List<WordSense>,
    val synonyms: List<String>,
)

/** Resuming closer than this to either end of the video starts it over, like the web. */
private const val RESUME_MARGIN_SECONDS = 15

/** Where to start [this] video: the saved position, unless it is finished or too close to either end. */
fun WatchProgress?.resumeSeconds(): Int {
    if (this == null || completed) return 0
    if (positionSeconds < RESUME_MARGIN_SECONDS) return 0
    if (durationSeconds > 0 && positionSeconds > durationSeconds - RESUME_MARGIN_SECONDS) return 0
    return positionSeconds
}

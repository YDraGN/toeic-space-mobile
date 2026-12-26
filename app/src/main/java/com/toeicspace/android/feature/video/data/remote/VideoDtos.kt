package com.toeicspace.android.feature.video.data.remote

import com.toeicspace.android.feature.video.domain.CatalogTopic
import com.toeicspace.android.feature.video.domain.CatalogTopicPage
import com.toeicspace.android.feature.video.domain.CatalogVideo
import com.toeicspace.android.feature.video.domain.LearningPath
import com.toeicspace.android.feature.video.domain.MyVideos
import com.toeicspace.android.feature.video.domain.OpenedVideo
import com.toeicspace.android.feature.video.domain.PathStep
import com.toeicspace.android.feature.video.domain.SubtitleCue
import com.toeicspace.android.feature.video.domain.SubtitleLanguage
import com.toeicspace.android.feature.video.domain.VideoSubtitles
import com.toeicspace.android.feature.video.domain.VideoTrack
import com.toeicspace.android.feature.video.domain.VideoWordInfo
import com.toeicspace.android.feature.video.domain.WatchProgress
import com.toeicspace.android.feature.video.domain.WatchedVideo
import com.toeicspace.android.feature.video.domain.WordSense
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlin.math.roundToInt

@Serializable
data class CatalogVideoDto(
    val videoId: String,
    val title: String = "",
    val duration: Int = 0,
    val channelTitle: String = "",
    val thumbnail: String = "",
    val cefr: String = "",
    val track: String = "",
)

@Serializable
data class CatalogTopicDto(
    val slug: String,
    val title: String = "",
    val tracks: Map<String, Int> = emptyMap(),
    val videos: List<CatalogVideoDto> = emptyList(),
    val hasMore: Boolean = false,
    val nextOffset: Int = 0,
)

@Serializable
data class CatalogHomeDto(
    val topics: List<CatalogTopicDto> = emptyList(),
)

@Serializable
data class CatalogTopicPageDto(
    val slug: String,
    val videos: List<CatalogVideoDto> = emptyList(),
    val hasMore: Boolean = false,
    val nextOffset: Int = 0,
)

@Serializable
data class ResolveVideoRequestDto(
    val url: String,
)

@Serializable
data class LangDto(
    val code: String,
    val name: String = "",
)

@Serializable
data class VideoResolveDto(
    val videoId: String,
    val title: String = "",
    val duration: Int = 0,
    val language: String = "",
    val manual: List<LangDto> = emptyList(),
    val auto: List<LangDto> = emptyList(),
)

/** Cues are compact arrays `[start, duration, text, wordOffsets?]` (see `SubtitleCue` in the backend). */
@Serializable
data class VideoSubtitlesDto(
    val videoId: String,
    val cues: Map<String, List<JsonArray>> = emptyMap(),
    val unavailable: List<String> = emptyList(),
    val levels: Map<String, String> = emptyMap(),
)

/** 202 body while the server prepares the tracks. */
@Serializable
data class SubtitlesProcessingDto(
    val status: String = "",
    val retryAfter: Int = 0,
)

@Serializable
data class WatchProgressDto(
    val videoId: String,
    val duration: Int = 0,
    val position: Int = 0,
    val percent: Int = 0,
    val completed: Boolean = false,
)

@Serializable
data class WatchProgressListDto(
    val items: List<WatchProgressDto> = emptyList(),
)

@Serializable
data class SaveProgressRequestDto(
    val position: Double,
    val duration: Double,
)

@Serializable
data class SaveProgressResultDto(
    val videoId: String,
    val position: Int = 0,
    val percent: Int = 0,
    val completed: Boolean = false,
)

@Serializable
data class GlossEntryDto(
    val meaning: String = "",
    val ipa: String = "",
    val partOfSpeech: String = "",
    val example: String = "",
    val exampleTranslation: String = "",
    val definition: String = "",
)

@Serializable
data class GlossRequestDto(
    val words: List<String>,
    val level: String,
)

@Serializable
data class GlossResultDto(
    val gloss: Map<String, GlossEntryDto> = emptyMap(),
)

@Serializable
data class WatchedVideoDto(
    val id: String,
    val videoId: String,
    val title: String = "",
    val duration: Int = 0,
    val isPublic: Boolean = false,
    val userName: String = "",
    val shareCount: Int = 0,
    val thumbnail: String = "",
)

@Serializable
data class MyVideosDto(
    val mine: List<WatchedVideoDto> = emptyList(),
    val shared: List<WatchedVideoDto> = emptyList(),
)

@Serializable
data class SetVideoPublicRequestDto(
    val isPublic: Boolean,
    val displayName: String?,
)

@Serializable
data class DuplicateShareDto(
    val count: Int = 0,
    val firstBy: String = "",
)

@Serializable
data class SetVideoPublicResultDto(
    val duplicate: DuplicateShareDto? = null,
)

@Serializable
data class CatalogPathVideoDto(
    val videoId: String,
    val title: String = "",
    val duration: Int = 0,
    val channelTitle: String = "",
    val thumbnail: String = "",
    val cefr: String = "",
    val track: String = "",
    val levelSource: String = "",
    val topicTitle: String = "",
)

@Serializable
data class CatalogPathDto(
    val tracks: Map<String, Int> = emptyMap(),
    val videos: List<CatalogPathVideoDto> = emptyList(),
)

/** The app only uses the path track; reader settings and listen mode belong to the web reader. */
@Serializable
data class VideoLearnerStateDto(
    val pathTrack: String? = null,
)

@Serializable
data class ReportUnplayableRequestDto(
    val videoId: String,
    val code: Int,
)

@Serializable
data class UnplayableResultDto(
    val hidden: Boolean = false,
)

@Serializable
data class WordDefinitionDto(
    val partOfSpeech: String = "",
    val definition: String = "",
    val example: String = "",
)

@Serializable
data class WordInfoDto(
    val word: String = "",
    val ipa: String = "",
    val partOfSpeech: String = "",
    val synonyms: List<String> = emptyList(),
    val definitions: List<WordDefinitionDto> = emptyList(),
    val base: GlossEntryDto = GlossEntryDto(),
)

internal fun CatalogVideoDto.toDomain() =
    CatalogVideo(
        videoId = videoId,
        title = title,
        durationSeconds = duration,
        channelTitle = channelTitle,
        thumbnailUrl = thumbnail,
        cefr = cefr,
        track = VideoTrack.fromApi(track),
    )

internal fun CatalogTopicDto.toDomain() =
    CatalogTopic(
        slug = slug,
        title = title,
        videos = videos.map { it.toDomain() },
        hasMore = hasMore,
        nextOffset = nextOffset,
        trackCounts = tracks.toTrackCounts(),
    )

private fun Map<String, Int>.toTrackCounts(): Map<VideoTrack, Int> =
    entries
        .mapNotNull { (key, count) -> VideoTrack.fromApi(key)?.let { it to count } }
        .toMap()

internal fun CatalogPathDto.toDomain(track: VideoTrack) =
    LearningPath(
        track = track,
        steps =
            videos.map {
                PathStep(
                    video =
                        CatalogVideo(
                            videoId = it.videoId,
                            title = it.title,
                            durationSeconds = it.duration,
                            channelTitle = it.channelTitle,
                            thumbnailUrl = it.thumbnail,
                            cefr = it.cefr,
                            track = VideoTrack.fromApi(it.track),
                        ),
                    topicTitle = it.topicTitle,
                    isLevelEstimated = it.levelSource != LEVEL_FROM_SUBTITLES,
                )
            },
        trackCounts = tracks.toTrackCounts(),
    )

private const val LEVEL_FROM_SUBTITLES = "subtitles"

internal fun MyVideosDto.toDomain() =
    MyVideos(mine = mine.map { it.toDomain() }, shared = shared.map { it.toDomain() })

private fun WatchedVideoDto.toDomain() =
    WatchedVideo(
        id = id,
        videoId = videoId,
        title = title,
        durationSeconds = duration,
        thumbnailUrl = thumbnail,
        isPublic = isPublic,
        sharerName = userName,
        shareCount = shareCount,
    )

internal fun CatalogTopicPageDto.toDomain() =
    CatalogTopicPage(
        slug = slug,
        videos = videos.map { it.toDomain() },
        hasMore = hasMore,
        nextOffset = nextOffset,
    )

internal fun VideoResolveDto.toDomain() =
    OpenedVideo(
        videoId = videoId,
        title = title,
        durationSeconds = duration,
        language = language,
        manual = manual.map { SubtitleLanguage(it.code, it.name) },
        auto = auto.map { SubtitleLanguage(it.code, it.name) },
    )

internal fun VideoSubtitlesDto.toDomain() =
    VideoSubtitles(
        videoId = videoId,
        cues = cues.mapValues { (_, list) -> list.mapNotNull { it.toCue() } },
        unavailable = unavailable,
        levels = levels,
    )

/** A malformed cue is skipped rather than failing the whole transcript. */
private fun JsonArray.toCue(): SubtitleCue? {
    if (size < CUE_MIN_SIZE) return null
    val start = (get(0) as? JsonPrimitive)?.doubleOrNull ?: return null
    val duration = (get(1) as? JsonPrimitive)?.doubleOrNull ?: 0.0
    val text = (get(2) as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return null
    return SubtitleCue(start = start, duration = duration, text = text)
}

private const val CUE_MIN_SIZE = 3

internal fun WatchProgressDto.toDomain() =
    WatchProgress(
        videoId = videoId,
        positionSeconds = position,
        durationSeconds = duration,
        percent = percent,
        completed = completed,
    )

internal fun SaveProgressResultDto.toDomain(durationSeconds: Double) =
    WatchProgress(
        videoId = videoId,
        positionSeconds = position,
        durationSeconds = durationSeconds.roundToInt(),
        percent = percent,
        completed = completed,
    )

internal fun WordInfoDto.toDomain(requested: String) =
    VideoWordInfo(
        word = word.ifBlank { requested },
        ipa = ipa.ifBlank { base.ipa },
        partOfSpeech = partOfSpeech.ifBlank { base.partOfSpeech },
        meaning = base.meaning,
        example = base.example,
        exampleTranslation = base.exampleTranslation,
        definitions =
            definitions
                .filter { it.definition.isNotBlank() }
                .map { WordSense(it.partOfSpeech, it.definition, it.example) },
        synonyms = synonyms.filter { it.isNotBlank() },
    )

internal fun GlossEntryDto.toDomain(requested: String) =
    VideoWordInfo(
        word = requested,
        ipa = ipa,
        partOfSpeech = partOfSpeech,
        meaning = meaning,
        example = example,
        exampleTranslation = exampleTranslation,
        definitions =
            listOf(WordSense(partOfSpeech = "", definition = definition, example = ""))
                .filter { it.definition.isNotBlank() },
        synonyms = emptyList(),
    )

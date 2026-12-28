package com.toeicspace.android.feature.video.domain

import com.toeicspace.android.core.common.AppResult
import kotlinx.coroutines.flow.SharedFlow

/** "Video song ngữ" (`toeic-space-be/docs/video.md`). The catalog is public; everything else needs an account. */
interface VideoRepository {
    /** Every position the server saved. The last one arrives after the watch page is gone, so lists listen here. */
    val savedProgress: SharedFlow<WatchProgress>

    suspend fun getCatalog(): AppResult<List<CatalogTopic>>

    suspend fun getCatalogTopicPage(
        slug: String,
        offset: Int,
        limit: Int = CATALOG_PAGE_SIZE,
    ): AppResult<CatalogTopicPage>

    /** Opens a video for the learner (it joins "Video của tôi") and lists its subtitle languages. */
    suspend fun openVideo(videoId: String): AppResult<OpenedVideo>

    /** At most two codes; the server answers "processing" while it prepares missing tracks. */
    suspend fun getSubtitles(
        videoId: String,
        languages: List<String>,
    ): AppResult<SubtitleFetch>

    suspend fun getWatchProgress(): AppResult<List<WatchProgress>>

    suspend fun saveWatchProgress(
        videoId: String,
        positionSeconds: Double,
        durationSeconds: Double,
    ): AppResult<WatchProgress>

    suspend fun getWordInfo(word: String): AppResult<VideoWordInfo>

    /** Meaning of a word or a phrase of at most [MAX_PHRASE_WORDS] words, with AI when the dictionaries have none. */
    suspend fun getPhraseInfo(phrase: String): AppResult<VideoWordInfo>

    suspend fun getMyVideos(): AppResult<MyVideos>

    /** Shares one of my videos under [sharerName], or stops. Not null when others already share it. */
    suspend fun setVideoPublic(
        id: String,
        isPublic: Boolean,
        sharerName: String,
    ): AppResult<DuplicateShare?>

    /** Takes the video off my list; its progress stays, and opening it again brings it back. */
    suspend fun removeMyVideo(id: String): AppResult<Unit>

    suspend fun getLearningPath(track: VideoTrack): AppResult<LearningPath>

    /** The path track the learner chose last, on any device; null when never chosen. */
    suspend fun getPathTrack(): AppResult<VideoTrack?>

    suspend fun savePathTrack(track: VideoTrack): AppResult<Unit>

    /** The player refused the video; the server checks with YouTube and hides it from the catalog if so. */
    suspend fun reportUnplayable(
        videoId: String,
        playerErrorCode: Int,
    ): AppResult<Unit>

    companion object {
        const val CATALOG_PAGE_SIZE = 12
    }
}

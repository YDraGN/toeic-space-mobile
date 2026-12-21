package com.toeicspace.android.feature.video.domain

import com.toeicspace.android.core.common.AppResult

/** "Video song ngữ" (`toeic-space-be/docs/video.md`). The catalog is public; everything else needs an account. */
interface VideoRepository {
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

    companion object {
        const val CATALOG_PAGE_SIZE = 12
    }
}

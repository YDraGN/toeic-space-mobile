package com.toeicspace.android.feature.video.data.repository

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.network.safeApiCall
import com.toeicspace.android.feature.video.data.remote.ResolveVideoRequestDto
import com.toeicspace.android.feature.video.data.remote.SaveProgressRequestDto
import com.toeicspace.android.feature.video.data.remote.SubtitlesProcessingDto
import com.toeicspace.android.feature.video.data.remote.VideoApiService
import com.toeicspace.android.feature.video.data.remote.VideoSubtitlesDto
import com.toeicspace.android.feature.video.data.remote.toDomain
import com.toeicspace.android.feature.video.domain.CatalogTopic
import com.toeicspace.android.feature.video.domain.CatalogTopicPage
import com.toeicspace.android.feature.video.domain.OpenedVideo
import com.toeicspace.android.feature.video.domain.SubtitleFetch
import com.toeicspace.android.feature.video.domain.VideoRepository
import com.toeicspace.android.feature.video.domain.VideoWordInfo
import com.toeicspace.android.feature.video.domain.WatchProgress
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import javax.inject.Inject

private const val HTTP_ACCEPTED = 202

/** Backend limits: ≤ 2 subtitle codes, positions clamped to 24 h, page size 1–30. */
private const val MAX_SUBTITLE_LANGUAGES = 2
private const val MAX_POSITION_SECONDS = 24 * 60 * 60.0
private const val MAX_PAGE_SIZE = 30
private const val DEFAULT_RETRY_AFTER_SECONDS = 3

internal class VideoRepositoryImpl
    @Inject
    constructor(
        private val api: VideoApiService,
        private val json: Json,
    ) : VideoRepository {
        override suspend fun getCatalog(): AppResult<List<CatalogTopic>> =
            safeApiCall(json) { api.getCatalog() }.map { home -> home.topics.map { it.toDomain() } }

        override suspend fun getCatalogTopicPage(
            slug: String,
            offset: Int,
            limit: Int,
        ): AppResult<CatalogTopicPage> =
            safeApiCall(json) {
                api.getCatalogTopic(slug, offset.coerceAtLeast(0), limit.coerceIn(1, MAX_PAGE_SIZE))
            }.map { it.toDomain() }

        override suspend fun openVideo(videoId: String): AppResult<OpenedVideo> =
            safeApiCall(
                json,
            ) { api.resolve(ResolveVideoRequestDto(url = videoId)) }.map { it.toDomain() }

        override suspend fun getSubtitles(
            videoId: String,
            languages: List<String>,
        ): AppResult<SubtitleFetch> {
            val codes = languages.filter { it.isNotBlank() }.distinct().take(MAX_SUBTITLE_LANGUAGES)
            return safeApiCall(json) {
                val response = api.getSubtitles(videoId, codes.joinToString(","))
                if (!response.isSuccessful) throw HttpException(response)
                val body = response.body() ?: throw HttpException(response)
                if (response.code() == HTTP_ACCEPTED) {
                    val processing =
                        json.decodeFromJsonElement(
                            SubtitlesProcessingDto.serializer(),
                            body,
                        )
                    SubtitleFetch.Processing(
                        processing.retryAfter.takeIf { it > 0 } ?: DEFAULT_RETRY_AFTER_SECONDS,
                    )
                } else {
                    SubtitleFetch.Ready(
                        json.decodeFromJsonElement(VideoSubtitlesDto.serializer(), body).toDomain(),
                    )
                }
            }
        }

        override suspend fun getWatchProgress(): AppResult<List<WatchProgress>> =
            safeApiCall(json) { api.getProgress() }.map { list -> list.items.map { it.toDomain() } }

        override suspend fun saveWatchProgress(
            videoId: String,
            positionSeconds: Double,
            durationSeconds: Double,
        ): AppResult<WatchProgress> {
            if (durationSeconds <= 0.0) return AppResult.Failure(AppError.Unknown)
            val duration = durationSeconds.coerceAtMost(MAX_POSITION_SECONDS)
            val position = positionSeconds.coerceIn(0.0, duration)
            return safeApiCall(json) {
                api.saveProgress(
                    videoId,
                    SaveProgressRequestDto(position = position, duration = duration),
                )
            }.map { it.toDomain(duration) }
        }

        override suspend fun getWordInfo(word: String): AppResult<VideoWordInfo> =
            safeApiCall(json) { api.getWordInfo(word) }.map { it.toDomain(word) }
    }

package com.toeicspace.android.feature.video.data.repository

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.network.safeApiCall
import com.toeicspace.android.feature.video.data.remote.GlossEntryDto
import com.toeicspace.android.feature.video.data.remote.GlossRequestDto
import com.toeicspace.android.feature.video.data.remote.ReportUnplayableRequestDto
import com.toeicspace.android.feature.video.data.remote.ResolveVideoRequestDto
import com.toeicspace.android.feature.video.data.remote.SaveProgressRequestDto
import com.toeicspace.android.feature.video.data.remote.SetVideoPublicRequestDto
import com.toeicspace.android.feature.video.data.remote.SubtitlesProcessingDto
import com.toeicspace.android.feature.video.data.remote.VideoApiService
import com.toeicspace.android.feature.video.data.remote.VideoLearnerStateDto
import com.toeicspace.android.feature.video.data.remote.VideoSubtitlesDto
import com.toeicspace.android.feature.video.data.remote.toDomain
import com.toeicspace.android.feature.video.domain.CatalogTopic
import com.toeicspace.android.feature.video.domain.CatalogTopicPage
import com.toeicspace.android.feature.video.domain.DuplicateShare
import com.toeicspace.android.feature.video.domain.LearningPath
import com.toeicspace.android.feature.video.domain.MyVideos
import com.toeicspace.android.feature.video.domain.OpenedVideo
import com.toeicspace.android.feature.video.domain.SubtitleFetch
import com.toeicspace.android.feature.video.domain.VideoRepository
import com.toeicspace.android.feature.video.domain.VideoTrack
import com.toeicspace.android.feature.video.domain.VideoWordInfo
import com.toeicspace.android.feature.video.domain.WatchProgress
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import javax.inject.Inject

private const val HTTP_ACCEPTED = 202

/** Backend limits: ≤ 2 subtitle codes, positions clamped to 24 h, page size 1–30. */
private const val MAX_SUBTITLE_LANGUAGES = 2
private const val MAX_POSITION_SECONDS = 24 * 60 * 60.0
private const val MAX_PAGE_SIZE = 30
private const val DEFAULT_RETRY_AFTER_SECONDS = 3
private const val MAX_SHARER_NAME = 200
private const val GLOSS_LEVEL_AI = "ai"
private const val SAVED_PROGRESS_BUFFER = 8

internal class VideoRepositoryImpl
    @Inject
    constructor(
        private val api: VideoApiService,
        private val json: Json,
    ) : VideoRepository {
        private val _savedProgress =
            MutableSharedFlow<WatchProgress>(
                extraBufferCapacity = SAVED_PROGRESS_BUFFER,
                onBufferOverflow = BufferOverflow.DROP_OLDEST,
            )
        override val savedProgress: SharedFlow<WatchProgress> = _savedProgress.asSharedFlow()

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
                .also { if (it is AppResult.Success) _savedProgress.tryEmit(it.data) }
        }

        override suspend fun getWordInfo(word: String): AppResult<VideoWordInfo> =
            safeApiCall(json) { api.getWordInfo(word) }.map { it.toDomain(word) }

        override suspend fun getPhraseInfo(phrase: String): AppResult<VideoWordInfo> =
            safeApiCall(json) {
                api.gloss(GlossRequestDto(words = listOf(phrase), level = GLOSS_LEVEL_AI))
            }.map { (it.gloss.values.firstOrNull() ?: GlossEntryDto()).toDomain(phrase) }

        override suspend fun getMyVideos(): AppResult<MyVideos> =
            safeApiCall(json) { api.getMyVideos() }.map { it.toDomain() }

        override suspend fun setVideoPublic(
            id: String,
            isPublic: Boolean,
            sharerName: String,
        ): AppResult<DuplicateShare?> {
            val name = sharerName.trim().take(MAX_SHARER_NAME).ifEmpty { null }
            return safeApiCall(json) {
                api.setPublic(
                    id,
                    SetVideoPublicRequestDto(isPublic, displayName = name.takeIf { isPublic }),
                )
            }.map { result -> result.duplicate?.let { DuplicateShare(it.count, it.firstBy) } }
        }

        override suspend fun removeMyVideo(id: String): AppResult<Unit> =
            safeApiCall(json) { api.removeMyVideo(id) }

        override suspend fun getLearningPath(track: VideoTrack): AppResult<LearningPath> =
            safeApiCall(json) { api.getPath(track.apiName) }.map { it.toDomain(track) }

        override suspend fun getPathTrack(): AppResult<VideoTrack?> =
            safeApiCall(json) { api.getLearnerState() }.map { VideoTrack.fromApi(it.pathTrack) }

        override suspend fun savePathTrack(track: VideoTrack): AppResult<Unit> =
            safeApiCall(json) {
                api.updateLearnerState(VideoLearnerStateDto(pathTrack = track.apiName))
            }.map { }

        override suspend fun reportUnplayable(
            videoId: String,
            playerErrorCode: Int,
        ): AppResult<Unit> =
            safeApiCall(json) {
                api.reportUnplayable(ReportUnplayableRequestDto(videoId, playerErrorCode))
            }.map { }
    }

package com.toeicspace.android.testing

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.video.domain.CatalogTopic
import com.toeicspace.android.feature.video.domain.CatalogTopicPage
import com.toeicspace.android.feature.video.domain.CatalogVideo
import com.toeicspace.android.feature.video.domain.OpenedVideo
import com.toeicspace.android.feature.video.domain.SubtitleCue
import com.toeicspace.android.feature.video.domain.SubtitleFetch
import com.toeicspace.android.feature.video.domain.SubtitleLanguage
import com.toeicspace.android.feature.video.domain.VIETNAMESE_CODE
import com.toeicspace.android.feature.video.domain.VideoRepository
import com.toeicspace.android.feature.video.domain.VideoSubtitles
import com.toeicspace.android.feature.video.domain.VideoTrack
import com.toeicspace.android.feature.video.domain.VideoWordInfo
import com.toeicspace.android.feature.video.domain.WatchProgress

fun testCatalogVideo(id: String) =
    CatalogVideo(
        videoId = id,
        title = "Video $id",
        durationSeconds = 120,
        channelTitle = "Channel",
        thumbnailUrl = "",
        cefr = "B1",
        track = VideoTrack.MEDIUM,
    )

val TestOpenedVideo =
    OpenedVideo(
        videoId = "vid00000001",
        title = "Ordering coffee",
        durationSeconds = 300,
        language = "en",
        manual = listOf(SubtitleLanguage("en", "English")),
        auto = emptyList(),
    )

val TestSubtitles =
    VideoSubtitles(
        videoId = "vid00000001",
        cues =
            mapOf(
                "en" to
                    listOf(
                        SubtitleCue(0.0, 2.0, "Hello there."),
                        SubtitleCue(2.0, 3.0, "Could I get a latte?"),
                        SubtitleCue(5.0, 2.0, "Thank you."),
                    ),
                VIETNAMESE_CODE to
                    listOf(
                        SubtitleCue(0.0, 2.0, "Xin chào."),
                        SubtitleCue(2.0, 3.0, "Cho tôi một ly latte nhé?"),
                        SubtitleCue(5.0, 2.0, "Cảm ơn."),
                    ),
            ),
        unavailable = emptyList(),
    )

class FakeVideoRepository : VideoRepository {
    var catalogResult: AppResult<List<CatalogTopic>> =
        AppResult.Success(
            listOf(
                CatalogTopic(
                    slug = "daily",
                    title = "Daily life",
                    videos = listOf(testCatalogVideo("a"), testCatalogVideo("b")),
                    hasMore = true,
                    nextOffset = 2,
                ),
                CatalogTopic(
                    slug = "travel",
                    title = "Travel",
                    videos = listOf(testCatalogVideo("c")),
                    hasMore = false,
                    nextOffset = 0,
                ),
            ),
        )
    var pageResult: AppResult<CatalogTopicPage> =
        AppResult.Success(
            CatalogTopicPage(
                slug = "daily",
                videos = listOf(testCatalogVideo("b"), testCatalogVideo("d")),
                hasMore = false,
                nextOffset = 0,
            ),
        )
    var openResult: AppResult<OpenedVideo> = AppResult.Success(TestOpenedVideo)
    var progressResult: AppResult<List<WatchProgress>> = AppResult.Success(emptyList())

    /** Answered in order; the last one repeats. */
    var subtitleResults: List<AppResult<SubtitleFetch>> =
        listOf(AppResult.Success(SubtitleFetch.Ready(TestSubtitles)))
    var wordResult: AppResult<VideoWordInfo> =
        AppResult.Success(
            VideoWordInfo(
                word = "latte",
                ipa = "/ˈlɑːteɪ/",
                partOfSpeech = "noun",
                meaning = "cà phê sữa",
                example = "",
                exampleTranslation = "",
                definitions = emptyList(),
                synonyms = emptyList(),
            ),
        )

    var catalogCalls = 0
    val pageRequests = mutableListOf<Pair<String, Int>>()
    var openCalls = 0
    val subtitleRequests = mutableListOf<List<String>>()
    val savedProgress = mutableListOf<Pair<Double, Double>>()
    val wordRequests = mutableListOf<String>()

    override suspend fun getCatalog(): AppResult<List<CatalogTopic>> {
        catalogCalls++
        return catalogResult
    }

    override suspend fun getCatalogTopicPage(
        slug: String,
        offset: Int,
        limit: Int,
    ): AppResult<CatalogTopicPage> {
        pageRequests += slug to offset
        return pageResult
    }

    override suspend fun openVideo(videoId: String): AppResult<OpenedVideo> {
        openCalls++
        return openResult
    }

    override suspend fun getSubtitles(
        videoId: String,
        languages: List<String>,
    ): AppResult<SubtitleFetch> {
        subtitleRequests += languages
        return subtitleResults[minOf(subtitleRequests.size - 1, subtitleResults.lastIndex)]
    }

    override suspend fun getWatchProgress(): AppResult<List<WatchProgress>> = progressResult

    override suspend fun saveWatchProgress(
        videoId: String,
        positionSeconds: Double,
        durationSeconds: Double,
    ): AppResult<WatchProgress> {
        savedProgress += positionSeconds to durationSeconds
        return AppResult.Success(
            WatchProgress(videoId, positionSeconds.toInt(), durationSeconds.toInt(), 0, false),
        )
    }

    override suspend fun getWordInfo(word: String): AppResult<VideoWordInfo> {
        wordRequests += word
        return wordResult
    }

    companion object {
        val Offline: AppResult.Failure = AppResult.Failure(AppError.Network)
    }
}

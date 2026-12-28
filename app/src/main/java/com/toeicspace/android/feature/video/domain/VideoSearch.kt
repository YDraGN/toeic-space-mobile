package com.toeicspace.android.feature.video.domain

import com.toeicspace.android.core.common.matchesSearch

/** Loaded videos whose title, channel or topic holds the [query]; a video in two topics counts once. */
fun List<CatalogTopic>.searchVideos(query: String): List<CatalogVideo> =
    flatMap { topic ->
        topic.videos.filter { matchesSearch(query, it.title, it.channelTitle, topic.title) }
    }.distinctBy { it.videoId }

fun List<WatchedVideo>.searchWatched(query: String): List<WatchedVideo> =
    filter { matchesSearch(query, it.title, it.sharerName) }

/** Places of the lines that hold the [query], in English or in Vietnamese. */
fun List<TranscriptLine>.searchLines(query: String): List<Int> =
    indices.filter { matchesSearch(query, this[it].text, this[it].translation) }

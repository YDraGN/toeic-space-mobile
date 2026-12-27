package com.toeicspace.android.feature.news.data.local

import com.toeicspace.android.core.database.OpenedArticleCard
import com.toeicspace.android.core.database.OpenedArticleEntity
import com.toeicspace.android.feature.news.data.remote.NewsArticleCardDto
import com.toeicspace.android.feature.news.data.remote.NewsArticleDetailDto
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/*
 * Database rows to and from the server's shapes, so a saved copy goes through the same
 * `toDomain()` as a fresh answer and looks the same on screen.
 */

internal fun NewsArticleDetailDto.toEntity(
    ownerId: String,
    openedAtMillis: Long,
    json: Json,
) = OpenedArticleEntity(
    ownerId = ownerId,
    slug = slug,
    titleEn = titleEn,
    titleVi = titleVi,
    summaryVi = summaryVi,
    stage = stage,
    topic = topic,
    minutes = minutes,
    wordCount = wordCount,
    sourceName = sourceName,
    sourceUrl = sourceUrl,
    author = author,
    publishedAt = publishedAt,
    attribution = attribution,
    coverUrl = coverUrl,
    coverAlt = coverAlt,
    coverCredit = coverCredit,
    paragraphsJson = json.encodeToString(paragraphs),
    vocabularyJson = json.encodeToString(vocabulary),
    openedAtMillis = openedAtMillis,
)

/** Null when an app update changed the shape of the saved text; it is then loaded again. */
internal fun OpenedArticleEntity.toDto(json: Json): NewsArticleDetailDto? =
    try {
        NewsArticleDetailDto(
            slug = slug,
            titleEn = titleEn,
            titleVi = titleVi,
            summaryVi = summaryVi,
            stage = stage,
            topic = topic,
            minutes = minutes,
            wordCount = wordCount,
            sourceName = sourceName,
            sourceUrl = sourceUrl,
            author = author,
            publishedAt = publishedAt,
            attribution = attribution,
            coverUrl = coverUrl,
            coverAlt = coverAlt,
            coverCredit = coverCredit,
            paragraphs = json.decodeFromString(paragraphsJson),
            vocabulary = json.decodeFromString(vocabularyJson),
        )
    } catch (_: SerializationException) {
        null
    }

internal fun OpenedArticleCard.toDto() =
    NewsArticleCardDto(
        slug = slug,
        titleEn = titleEn,
        titleVi = titleVi,
        summaryVi = summaryVi,
        sourceName = sourceName,
        publishedAt = publishedAt,
        stage = stage,
        topic = topic,
        minutes = minutes,
        wordCount = wordCount,
        coverUrl = coverUrl,
        coverAlt = coverAlt,
    )

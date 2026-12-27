package com.toeicspace.android.core.database

import androidx.room.Entity

/**
 * A news article the reader has opened. The text is public, but which articles someone read is
 * not, so each row belongs to one [ownerId] (see [OfflineOwner]).
 */
@Entity(tableName = "news_opened_articles", primaryKeys = ["ownerId", "slug"])
data class OpenedArticleEntity(
    val ownerId: String,
    val slug: String,
    val titleEn: String,
    val titleVi: String?,
    val summaryVi: String?,
    val stage: String?,
    val topic: String?,
    val minutes: Int,
    val wordCount: Int,
    val sourceName: String,
    val sourceUrl: String,
    val author: String?,
    val publishedAt: String?,
    val attribution: String,
    val coverUrl: String?,
    val coverAlt: String?,
    val coverCredit: String?,
    /** Paragraphs with their translation, as JSON: they are only ever read as a whole. */
    val paragraphsJson: String,
    /** The article's word list, as JSON. */
    val vocabularyJson: String,
    val openedAtMillis: Long,
)

/** What the article list needs of an [OpenedArticleEntity], without its text. */
data class OpenedArticleCard(
    val slug: String,
    val titleEn: String,
    val titleVi: String?,
    val summaryVi: String?,
    val stage: String?,
    val topic: String?,
    val minutes: Int,
    val wordCount: Int,
    val sourceName: String,
    val publishedAt: String?,
    val coverUrl: String?,
    val coverAlt: String?,
)

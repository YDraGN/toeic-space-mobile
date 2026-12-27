package com.toeicspace.android.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

@Dao
interface NewsDao {
    @Query("SELECT * FROM news_opened_articles WHERE ownerId = :ownerId AND slug = :slug")
    suspend fun openedArticle(
        ownerId: String,
        slug: String,
    ): OpenedArticleEntity?

    /** Last opened first. */
    @Query(
        "SELECT slug, titleEn, titleVi, summaryVi, stage, topic, minutes, wordCount, sourceName, " +
            "publishedAt, coverUrl, coverAlt FROM news_opened_articles " +
            "WHERE ownerId = :ownerId ORDER BY openedAtMillis DESC",
    )
    suspend fun openedArticles(ownerId: String): List<OpenedArticleCard>

    /** Saves [article] and keeps only the [keep] articles its owner opened last. */
    @Transaction
    suspend fun saveOpenedArticle(
        article: OpenedArticleEntity,
        keep: Int,
    ) {
        upsertOpenedArticle(article)
        trimOpenedArticles(article.ownerId, keep)
    }

    @Query(
        "UPDATE news_opened_articles SET openedAtMillis = :openedAtMillis " +
            "WHERE ownerId = :ownerId AND slug = :slug",
    )
    suspend fun markArticleOpened(
        ownerId: String,
        slug: String,
        openedAtMillis: Long,
    )

    @Query("DELETE FROM news_opened_articles WHERE ownerId = :ownerId AND slug = :slug")
    suspend fun deleteOpenedArticle(
        ownerId: String,
        slug: String,
    )

    /** Removes what every other account opened on this device. */
    @Query("DELETE FROM news_opened_articles WHERE ownerId != :ownerId")
    suspend fun deleteOpenedArticlesExceptOf(ownerId: String)

    // Steps of the transaction above.

    @Upsert
    suspend fun upsertOpenedArticle(article: OpenedArticleEntity)

    @Query(
        "DELETE FROM news_opened_articles WHERE ownerId = :ownerId AND slug NOT IN (" +
            "SELECT slug FROM news_opened_articles WHERE ownerId = :ownerId " +
            "ORDER BY openedAtMillis DESC LIMIT :keep)",
    )
    suspend fun trimOpenedArticles(
        ownerId: String,
        keep: Int,
    )
}

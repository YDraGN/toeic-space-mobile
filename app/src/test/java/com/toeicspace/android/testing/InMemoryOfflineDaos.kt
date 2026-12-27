package com.toeicspace.android.testing

import com.toeicspace.android.core.database.NewsDao
import com.toeicspace.android.core.database.OpenedArticleCard
import com.toeicspace.android.core.database.OpenedArticleEntity
import com.toeicspace.android.core.database.OpenedSetEntity
import com.toeicspace.android.core.database.OpenedWordEntity
import com.toeicspace.android.core.database.VocabularyDao
import com.toeicspace.android.core.database.VocabularySetEntity
import com.toeicspace.android.core.database.VocabularyStageEntity

/**
 * The tables as lists, for tests that run without Android. The queries themselves are checked
 * against a real database in `ToeicSpaceDatabaseTest` (androidTest).
 */
class InMemoryVocabularyDao : VocabularyDao {
    val stages = mutableListOf<VocabularyStageEntity>()
    val sets = mutableListOf<VocabularySetEntity>()
    val openedSets = mutableListOf<OpenedSetEntity>()
    val openedWords = mutableListOf<OpenedWordEntity>()

    override suspend fun stages(): List<VocabularyStageEntity> = stages.sortedBy { it.position }

    override suspend fun deleteStages() {
        stages.clear()
    }

    override suspend fun insertStages(stages: List<VocabularyStageEntity>) {
        this.stages += stages
    }

    override suspend fun deleteSetsWithoutStage() {
        sets.removeAll { set -> stages.none { it.id == set.stageId } }
    }

    override suspend fun setsOf(stageId: String): List<VocabularySetEntity> =
        sets.filter { it.stageId == stageId }.sortedBy { it.position }

    override suspend fun deleteSetsOf(stageId: String) {
        sets.removeAll { it.stageId == stageId }
    }

    override suspend fun insertSets(sets: List<VocabularySetEntity>) {
        this.sets += sets
    }

    override suspend fun findOpenedSet(
        ownerId: String,
        setId: String,
    ): OpenedSetEntity? = openedSets.firstOrNull { it.ownerId == ownerId && it.setId == setId }

    override suspend fun openedWords(
        ownerId: String,
        setId: String,
    ): List<OpenedWordEntity> =
        openedWords
            .filter { it.ownerId == ownerId && it.setId == setId }
            .sortedBy { it.position }

    override suspend fun upsertOpenedSet(set: OpenedSetEntity) {
        openedSets.removeAll { it.ownerId == set.ownerId && it.setId == set.setId }
        openedSets += set
    }

    override suspend fun insertOpenedWords(words: List<OpenedWordEntity>) {
        openedWords += words
    }

    override suspend fun deleteOpenedWords(
        ownerId: String,
        setId: String,
    ) {
        openedWords.removeAll { it.ownerId == ownerId && it.setId == setId }
    }

    override suspend fun trimOpenedSets(
        ownerId: String,
        keep: Int,
    ) {
        val mine = openedSets.filter { it.ownerId == ownerId }
        removeSets(mine.sortedByDescending { it.openedAtMillis }.drop(keep))
    }

    override suspend fun markSetOpened(
        ownerId: String,
        setId: String,
        openedAtMillis: Long,
    ) {
        openedSets.replaceAll {
            if (it.ownerId == ownerId && it.setId == setId) {
                it.copy(openedAtMillis = openedAtMillis)
            } else {
                it
            }
        }
    }

    override suspend fun deleteOpenedSet(
        ownerId: String,
        setId: String,
    ) = removeSets(openedSets.filter { it.ownerId == ownerId && it.setId == setId })

    override suspend fun deleteOpenedSetsExceptOf(ownerId: String) =
        removeSets(openedSets.filter { it.ownerId != ownerId })

    /** Words go with their set, like the foreign key does. */
    private fun removeSets(removed: List<OpenedSetEntity>) {
        openedSets.removeAll(removed)
        openedWords.removeAll { word ->
            removed.any { it.ownerId == word.ownerId && it.setId == word.setId }
        }
    }
}

class InMemoryNewsDao : NewsDao {
    val articles = mutableListOf<OpenedArticleEntity>()

    override suspend fun openedArticle(
        ownerId: String,
        slug: String,
    ): OpenedArticleEntity? = articles.firstOrNull { it.ownerId == ownerId && it.slug == slug }

    override suspend fun openedArticles(ownerId: String): List<OpenedArticleCard> =
        articles
            .filter { it.ownerId == ownerId }
            .sortedByDescending { it.openedAtMillis }
            .map {
                OpenedArticleCard(
                    slug = it.slug,
                    titleEn = it.titleEn,
                    titleVi = it.titleVi,
                    summaryVi = it.summaryVi,
                    stage = it.stage,
                    topic = it.topic,
                    minutes = it.minutes,
                    wordCount = it.wordCount,
                    sourceName = it.sourceName,
                    publishedAt = it.publishedAt,
                    coverUrl = it.coverUrl,
                    coverAlt = it.coverAlt,
                )
            }

    override suspend fun upsertOpenedArticle(article: OpenedArticleEntity) {
        deleteOpenedArticle(article.ownerId, article.slug)
        articles += article
    }

    override suspend fun trimOpenedArticles(
        ownerId: String,
        keep: Int,
    ) {
        val mine = articles.filter { it.ownerId == ownerId }
        articles.removeAll(mine.sortedByDescending { it.openedAtMillis }.drop(keep))
    }

    override suspend fun markArticleOpened(
        ownerId: String,
        slug: String,
        openedAtMillis: Long,
    ) {
        articles.replaceAll {
            if (it.ownerId == ownerId && it.slug == slug) {
                it.copy(openedAtMillis = openedAtMillis)
            } else {
                it
            }
        }
    }

    override suspend fun deleteOpenedArticle(
        ownerId: String,
        slug: String,
    ) {
        articles.removeAll { it.ownerId == ownerId && it.slug == slug }
    }

    override suspend fun deleteOpenedArticlesExceptOf(ownerId: String) {
        articles.removeAll { it.ownerId != ownerId }
    }
}

package com.toeicspace.android.core.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** The queries against a real SQLite; repository tests use lists in place of the tables. */
@RunWith(AndroidJUnit4::class)
class ToeicSpaceDatabaseTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder(
                InstrumentationRegistry.getInstrumentation().targetContext,
                ToeicSpaceDatabase::class.java,
            ).build()
    private val vocabularyDao = database.vocabularyDao()
    private val newsDao = database.newsDao()

    @After
    fun tearDown() = database.close()

    private fun openedSet(
        ownerId: String,
        setId: String,
        openedAtMillis: Long,
    ) = OpenedSetWithWords(
        set =
            OpenedSetEntity(
                ownerId = ownerId,
                setId = setId,
                stageId = "s1",
                stageTitle = "Stage",
                title = setId,
                position = 1,
                previousSetId = null,
                nextSetId = null,
                openedAtMillis = openedAtMillis,
            ),
        words =
            (0..1).map { position ->
                OpenedWordEntity(
                    ownerId = ownerId,
                    setId = setId,
                    position = position,
                    wordId = "w$position",
                    headword = "word $position",
                    phonetic = null,
                    partOfSpeech = "Noun",
                    meaningVi = "",
                    definitionEn = null,
                    example = null,
                    exampleVi = null,
                )
            },
    )

    private fun article(
        ownerId: String,
        slug: String,
        openedAtMillis: Long,
    ) = OpenedArticleEntity(
        ownerId = ownerId,
        slug = slug,
        titleEn = slug,
        titleVi = null,
        summaryVi = null,
        stage = null,
        topic = null,
        minutes = 1,
        wordCount = 1,
        sourceName = "",
        sourceUrl = "",
        author = null,
        publishedAt = null,
        attribution = "",
        coverUrl = null,
        coverAlt = null,
        coverCredit = null,
        paragraphsJson = "[]",
        vocabularyJson = "[]",
        openedAtMillis = openedAtMillis,
    )

    @Test
    fun openedSets_keepTheLastOnesOfEachOwnerAndDropTheirWords() =
        runBlocking {
            vocabularyDao.saveOpenedSet(openedSet("u1", "a", 1), keep = 2)
            vocabularyDao.saveOpenedSet(openedSet("u2", "a", 1), keep = 2)
            vocabularyDao.saveOpenedSet(openedSet("u1", "b", 2), keep = 2)
            vocabularyDao.markSetOpened("u1", "a", 3)
            vocabularyDao.saveOpenedSet(openedSet("u1", "c", 4), keep = 2)

            assertNull(vocabularyDao.openedSet("u1", "b"))
            assertEquals(emptyList<OpenedWordEntity>(), vocabularyDao.openedWords("u1", "b"))
            assertEquals(2, vocabularyDao.openedSet("u1", "a")?.words?.size)
            assertEquals(2, vocabularyDao.openedSet("u2", "a")?.words?.size)
        }

    @Test
    fun openedSet_savedAgainReplacesItsWords() =
        runBlocking {
            val set = openedSet("u1", "a", 1)
            vocabularyDao.saveOpenedSet(set, keep = 2)
            vocabularyDao.saveOpenedSet(set.copy(words = set.words.take(1)), keep = 2)

            assertEquals(1, vocabularyDao.openedSet("u1", "a")?.words?.size)
        }

    @Test
    fun stages_replacedDropTheSetsOfRemovedStages() =
        runBlocking {
            val stage = VocabularyStageEntity("s1", "Stage", null, 1, null, 1, 1)
            val set = VocabularySetEntity("a", "s1", "Set", 1, 1, listOf("x", "y"), null)
            vocabularyDao.replaceStages(listOf(stage))
            vocabularyDao.replaceSetsOf("s1", listOf(set))
            assertEquals(listOf(set), vocabularyDao.setsOf("s1"))

            vocabularyDao.replaceStages(listOf(stage.copy(id = "s2")))

            assertEquals(emptyList<VocabularySetEntity>(), vocabularyDao.setsOf("s1"))
        }

    @Test
    fun articles_keepTheLastOnesOfTheirOwnerNewestFirst() =
        runBlocking {
            newsDao.saveOpenedArticle(article("u2", "a", 1), keep = 2)
            listOf("a", "b", "c").forEachIndexed { index, slug ->
                newsDao.saveOpenedArticle(article("u1", slug, index.toLong()), keep = 2)
            }
            assertEquals(listOf("c", "b"), newsDao.openedArticles("u1").map { it.slug })
            assertEquals(listOf("a"), newsDao.openedArticles("u2").map { it.slug })

            newsDao.deleteOpenedArticlesExceptOf("u1")
            assertEquals(emptyList<OpenedArticleCard>(), newsDao.openedArticles("u2"))
            assertEquals(2, newsDao.openedArticles("u1").size)
        }
}

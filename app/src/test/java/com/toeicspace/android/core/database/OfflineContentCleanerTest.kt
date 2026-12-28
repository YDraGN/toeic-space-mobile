package com.toeicspace.android.core.database

import com.toeicspace.android.core.model.AuthUser
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.feature.news.data.local.toEntity
import com.toeicspace.android.feature.news.data.remote.NewsArticleDetailDto
import com.toeicspace.android.feature.vocabulary.data.local.toEntity
import com.toeicspace.android.feature.vocabulary.data.remote.SetDetailDto
import com.toeicspace.android.feature.vocabulary.data.remote.StageDto
import com.toeicspace.android.feature.vocabulary.data.remote.WordDto
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.InMemoryNewsDao
import com.toeicspace.android.testing.InMemoryVocabularyDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineContentCleanerTest {
    private val vocabularyDao = InMemoryVocabularyDao()
    private val newsDao = InMemoryNewsDao()
    private val lan = AuthUser("u1", "Lan", "lan@example.com", UserRole.User)
    private val minh = AuthUser("u2", "Minh", "minh@example.com", UserRole.User)

    private suspend fun open(ownerId: String) {
        vocabularyDao.saveOpenedSet(
            SetDetailDto(
                id = "set1",
                stageId = "s1",
                title = "Bài 01",
                words = listOf(WordDto(id = "w1", headword = "agenda")),
            ).toEntity(ownerId, openedAtMillis = 1),
            keep = 5,
        )
        newsDao.saveOpenedArticle(
            NewsArticleDetailDto(slug = "a1", titleEn = "First")
                .toEntity(ownerId, openedAtMillis = 1, json = Json),
            keep = 5,
        )
    }

    private fun TestScope.follow(session: FakeSessionRepository) {
        backgroundScope.launch {
            OfflineContentCleaner(OfflineOwner(session), vocabularyDao, newsDao).followSession()
        }
        runCurrent()
    }

    private fun owners(): Set<String> =
        (
            vocabularyDao.openedSets.map { it.ownerId } +
                vocabularyDao.openedWords.map { it.ownerId } +
                newsDao.articles.map { it.ownerId }
        ).toSet()

    @Test
    fun `signing out deletes what the account opened and keeps the shared roadmap`() =
        runTest {
            vocabularyDao.replaceStages(listOf(StageDto(id = "s1", title = "Khởi động").toEntity()))
            open(lan.id)
            val session = FakeSessionRepository(user = lan)
            follow(session)
            assertEquals(setOf(lan.id), owners())

            session.signOut()
            runCurrent()

            assertTrue(owners().isEmpty())
            assertEquals(1, vocabularyDao.stages.size)
        }

    @Test
    fun `another account signing in leaves nothing of the one before`() =
        runTest {
            open(lan.id)
            val session = FakeSessionRepository(user = lan)
            follow(session)

            session.signIn(minh)
            open(minh.id)
            runCurrent()

            assertEquals(setOf(minh.id), owners())
        }

    @Test
    fun `rows left by a session that ended while the app was closed go at the next start`() =
        runTest {
            open(lan.id)
            open(GUEST_OWNER_ID)

            follow(FakeSessionRepository(isGuest = true))

            assertEquals(setOf(GUEST_OWNER_ID), owners())
        }
}

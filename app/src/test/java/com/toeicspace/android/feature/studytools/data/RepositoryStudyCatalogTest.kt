package com.toeicspace.android.feature.studytools.data

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.dictation.domain.StageState
import com.toeicspace.android.feature.studytools.alarm.testUser
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.domain.StudyKind
import com.toeicspace.android.feature.studytools.domain.StudyLessons
import com.toeicspace.android.feature.studytools.domain.StudyStatus
import com.toeicspace.android.testing.FakeCourseRepository
import com.toeicspace.android.testing.FakeDictationRepository
import com.toeicspace.android.testing.FakeEnrollmentRepository
import com.toeicspace.android.testing.FakeExamRepository
import com.toeicspace.android.testing.FakeGrammarRepository
import com.toeicspace.android.testing.FakeNewsRepository
import com.toeicspace.android.testing.FakeReviewRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.FakeVideoRepository
import com.toeicspace.android.testing.FakeVocabularyRepository
import com.toeicspace.android.testing.testLevel
import com.toeicspace.android.testing.testNewsSummary
import com.toeicspace.android.testing.testRoadmap
import com.toeicspace.android.testing.testStage
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RepositoryStudyCatalogTest {
    private val session = FakeSessionRepository(user = testUser("an"))
    private val dictation = FakeDictationRepository()
    private val news = FakeNewsRepository()
    private val review = FakeReviewRepository()
    private val catalog =
        RepositoryStudyCatalog(
            sessionRepository = session,
            dictation = dictation,
            news = news,
            grammar = FakeGrammarRepository(),
            vocabulary = FakeVocabularyRepository(),
            review = review,
            video = FakeVideoRepository(),
            exam = FakeExamRepository(),
            enrollment = FakeEnrollmentRepository(),
            courses = FakeCourseRepository(),
        )

    private val roadmap =
        testRoadmap(
            levels =
                listOf(
                    testLevel(1, listOf(testStage(1, StageState.DONE, passed = 10))),
                    testLevel(
                        2,
                        listOf(
                            testStage(1, StageState.DONE, passed = 10),
                            testStage(2, StageState.CURRENT, passed = 4),
                            testStage(3),
                        ),
                    ),
                ),
        )

    private suspend fun lessons(
        kind: StudyKind,
        group: String? = null,
    ): StudyLessons = (catalog.lessons(kind, group) as AppResult.Success).data

    @Test
    fun `dictation opens on the level in progress with the state of each stage`() =
        runTest {
            dictation.roadmap = AppResult.Success(roadmap)
            val lessons = lessons(StudyKind.DICTATION)
            assertEquals("2", lessons.selectedGroup)
            assertEquals(
                listOf(StudyStatus.DONE, StudyStatus.DOING, StudyStatus.LOCKED),
                lessons.items.map { it.status },
            )
            assertEquals("1", lessons(StudyKind.DICTATION, "1").selectedGroup)
        }

    @Test
    fun `the next stage is where the learner is by then`() =
        runTest {
            dictation.roadmap = AppResult.Success(roadmap)
            val next = catalog.next(StudyKind.DICTATION)
            assertEquals("2", next?.group)
            assertEquals(2, next?.order)
        }

    @Test
    fun `nothing is known about the next lesson offline`() =
        runTest {
            dictation.roadmap = AppResult.Failure(AppError.Network)
            assertNull(catalog.next(StudyKind.DICTATION))
        }

    @Test
    fun `the next article is one being read, else the first unread`() =
        runTest {
            news.articles =
                listOf(
                    testNewsSummary("read").copy(done = true),
                    testNewsSummary("new"),
                )
            assertEquals("new", catalog.next(StudyKind.NEWS)?.id)
            news.articles =
                listOf(testNewsSummary("new"), testNewsSummary("open").copy(readingSeconds = 60))
            assertEquals("open", catalog.next(StudyKind.NEWS)?.id)
        }

    @Test
    fun `due words come before new ones`() =
        runTest {
            assertEquals(StudyContent.DueWords, catalog.next(StudyKind.VOCABULARY))
            review.summary = AppResult.Failure(AppError.Network)
            assertFalse(catalog.next(StudyKind.VOCABULARY)?.isDueWords == true)
        }

    @Test
    fun `a guest sees lessons without a status`() =
        runTest {
            session.signOut()
            session.continueAsGuest()
            assertTrue(lessons(StudyKind.VOCABULARY).items.all { it.status == null })
            assertTrue(lessons(StudyKind.PART, "5").items.all { it.status == null })
            assertEquals("set1", catalog.next(StudyKind.VOCABULARY)?.id)
        }

    @Test
    fun `counts leave out what cannot be loaded`() =
        runTest {
            dictation.roadmap = AppResult.Failure(AppError.Network)
            val counts = catalog.counts().last()
            assertNull(counts[StudyKind.DICTATION])
            assertEquals(44, counts[StudyKind.GRAMMAR]?.total)
            assertEquals(40, counts[StudyKind.VOCABULARY]?.done)
        }
}

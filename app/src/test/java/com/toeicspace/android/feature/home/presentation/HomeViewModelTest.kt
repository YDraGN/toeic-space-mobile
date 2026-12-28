package com.toeicspace.android.feature.home.presentation

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.model.AuthUser
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.feature.classes.domain.StudentClassStatus
import com.toeicspace.android.feature.dictation.domain.DictationContinue
import com.toeicspace.android.feature.dictation.domain.StageState
import com.toeicspace.android.feature.vocabulary.domain.ActiveReview
import com.toeicspace.android.feature.vocabulary.domain.Fetched
import com.toeicspace.android.feature.vocabulary.domain.ReviewSource
import com.toeicspace.android.feature.vocabulary.domain.ReviewSummary
import com.toeicspace.android.testing.FakeDictationRepository
import com.toeicspace.android.testing.FakeEnrollmentRepository
import com.toeicspace.android.testing.FakeReviewRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.FakeStudentClassRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.testClass
import com.toeicspace.android.testing.testLevel
import com.toeicspace.android.testing.testMyCourse
import com.toeicspace.android.testing.testRoadmap
import com.toeicspace.android.testing.testStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val enrollment =
        FakeEnrollmentRepository(myCourses = listOf(testMyCourse("c9"), testMyCourse("c1")))
    private val review = FakeReviewRepository()
    private val classes = FakeStudentClassRepository()
    private val dictation = FakeDictationRepository()
    private val user =
        AuthUser(id = "u1", fullName = "Lan", email = "lan@example.com", role = UserRole.User)
    private val session = FakeSessionRepository(isOnboardingCompleted = true, user = user)

    private fun viewModel() = HomeViewModel(enrollment, review, classes, dictation, session)

    private fun startedRoadmap() =
        testRoadmap(
            levels =
                listOf(
                    testLevel(
                        1,
                        listOf(
                            testStage(1, StageState.DONE, passed = 10),
                            testStage(2, StageState.CURRENT, passed = 4),
                        ),
                    ),
                ),
        )

    @Test
    fun `every row comes from its own repository`() {
        classes.list =
            AppResult.Success(
                listOf(
                    testClass("k1"),
                    testClass("k2", StudentClassStatus.ARCHIVED),
                    testClass("k3"),
                ),
            )
        dictation.roadmap = AppResult.Success(startedRoadmap())

        val state = viewModel().uiState.value

        assertFalse(state.isLoading)
        // The newest enrollment, asked for as a single item.
        assertEquals("c9", state.course?.courseId)
        assertEquals("" to 1, enrollment.myCoursesRequests.single())
        assertEquals(5, state.review?.due)
        assertTrue(state.showReview)
        // Archived classes are not "in progress".
        assertEquals(listOf("k1", "k3"), state.classes.map { it.id })
        assertEquals(
            DictationContinue(1, 2, 102, "Stage 2", passed = 4, total = 10),
            state.dictation,
        )
        // Dictation has its own card, so it is not one of the rows.
        assertEquals(3, state.openTasks)
        assertFalse(state.isEmpty)
    }

    @Test
    fun `a paused class stays on the page after the running ones, but is no task`() {
        val paused = testClass("k1", StudentClassStatus.PAUSED)
        classes.list = AppResult.Success(listOf(paused, testClass("k2")))
        val both = viewModel().uiState.value
        assertEquals(listOf("k2", "k1"), both.classes.map { it.id })

        classes.list = AppResult.Success(listOf(paused))
        val onlyPaused = viewModel().uiState.value
        assertEquals(listOf("k1"), onlyPaused.classes.map { it.id })
        assertEquals(both.openTasks - 1, onlyPaused.openTasks)
    }

    @Test
    fun `a failing source only hides its own row`() {
        enrollment.myCoursesFailure = AppError.Network
        review.summary = AppResult.Failure(AppError.ServerUnreachable)
        classes.list = AppResult.Success(listOf(testClass("k1")))
        dictation.roadmap = AppResult.Failure(AppError.Unknown)

        val state = viewModel().uiState.value

        assertNull(state.course)
        assertNull(state.review)
        assertNull(state.dictation)
        assertEquals(1, state.classes.size)
        assertFalse(state.isEmpty)
    }

    @Test
    fun `nothing to show is the empty state`() {
        enrollment.myCourses = emptyList()
        review.summary = AppResult.Success(Fetched(summary(due = 0, reviewedToday = 0)))
        classes.list = AppResult.Success(emptyList())

        val state = viewModel().uiState.value

        assertFalse(state.showReview)
        assertTrue(state.isEmpty)
        assertEquals(0, state.openTasks)
    }

    @Test
    fun `review done today stays as a ticked row but is not an open task`() {
        review.summary = AppResult.Success(Fetched(summary(due = 0, reviewedToday = 8)))
        enrollment.myCourses = emptyList()

        val state = viewModel().uiState.value

        assertTrue(state.showReview)
        assertEquals(0, state.openTasks)
    }

    @Test
    fun `a full session meets the daily goal and ticks the row even with words still due`() {
        // 30 words were due; one 20-question session meets the goal of 20 and leaves 10 due.
        review.summary = AppResult.Success(Fetched(summary(due = 10, reviewedToday = 20)))
        enrollment.myCourses = emptyList()

        val state = viewModel().uiState.value

        assertTrue(state.showReview)
        assertTrue(state.reviewDone)
        assertEquals(0, state.openTasks)
    }

    @Test
    fun `a quiz left half-way keeps the row open`() {
        val paused = ActiveReview(id = "r1", source = ReviewSource.DUE, position = 12, total = 20)
        review.summary =
            AppResult.Success(
                Fetched(summary(due = 8, reviewedToday = 25).copy(activeReview = paused)),
            )
        enrollment.myCourses = emptyList()

        val state = viewModel().uiState.value

        assertFalse(state.reviewDone)
        assertEquals(1, state.openTasks)
    }

    @Test
    fun `below the daily goal with words due the row stays open`() {
        review.summary = AppResult.Success(Fetched(summary(due = 15, reviewedToday = 5)))
        enrollment.myCourses = emptyList()

        assertFalse(viewModel().uiState.value.reviewDone)
    }

    @Test
    fun `a learner who never played dictation gets no dictation row`() {
        dictation.roadmap = AppResult.Success(testRoadmap())

        assertNull(viewModel().uiState.value.dictation)
    }

    @Test
    fun `coming back to the tab reloads the rows`() {
        val vm = viewModel()
        enrollment.myCourses = listOf(testMyCourse("c2"))

        vm.onRefresh()

        assertEquals(
            "c2",
            vm.uiState.value.course
                ?.courseId,
        )
        assertEquals(2, review.summaryRequests)
    }

    @Test
    fun `guests load nothing`() {
        val vm =
            HomeViewModel(
                enrollment,
                review,
                classes,
                dictation,
                FakeSessionRepository(isOnboardingCompleted = true, isGuest = true),
            )

        vm.onRefresh()

        assertTrue(enrollment.myCoursesRequests.isEmpty())
        assertEquals(0, review.summaryRequests)
        assertEquals(0, dictation.roadmapCalls)
    }

    private fun summary(
        due: Int,
        reviewedToday: Int,
    ) = ReviewSummary(
        due = due,
        reviewedToday = reviewedToday,
        dailyGoal = 20,
        streakDays = 1,
        mistakes = 0,
        learned = 10,
        activeReview = null,
    )

    @Test
    fun `the dictation card follows a stage saved after leaving it`() {
        val vm = viewModel()
        dictation.roadmap = AppResult.Success(startedRoadmap())

        dictation.learnerStateSaved.tryEmit(Unit)

        assertNotNull(vm.uiState.value.dictation)
    }
}

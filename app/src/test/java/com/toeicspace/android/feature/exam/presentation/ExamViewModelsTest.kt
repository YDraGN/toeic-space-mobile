package com.toeicspace.android.feature.exam.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.model.AuthUser
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.feature.exam.domain.ActiveSetAttempt
import com.toeicspace.android.feature.exam.domain.ActiveTestAttempt
import com.toeicspace.android.feature.exam.domain.AttemptMode
import com.toeicspace.android.feature.exam.domain.AttemptPage
import com.toeicspace.android.feature.exam.domain.AttemptStatus
import com.toeicspace.android.feature.exam.domain.AttemptSummary
import com.toeicspace.android.feature.exam.domain.PracticeSelection
import com.toeicspace.android.feature.exam.domain.RetakeScope
import com.toeicspace.android.feature.exam.domain.SetProgress
import com.toeicspace.android.feature.exam.domain.testAttempt
import com.toeicspace.android.feature.exam.navigation.ExamResultDestination
import com.toeicspace.android.feature.exam.navigation.ExamSetDestination
import com.toeicspace.android.feature.exam.navigation.ExamTestDestination
import com.toeicspace.android.feature.exam.presentation.detail.PracticeSetViewModel
import com.toeicspace.android.feature.exam.presentation.detail.TestDetailViewModel
import com.toeicspace.android.feature.exam.presentation.home.ExamHomeViewModel
import com.toeicspace.android.feature.exam.presentation.home.ExamSegment
import com.toeicspace.android.feature.exam.presentation.result.ExamResultViewModel
import com.toeicspace.android.testing.FakeExamRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ExamViewModelsTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeExamRepository()
    private val user =
        AuthUser(id = "u1", fullName = "Lan", email = "lan@example.com", role = UserRole.User)

    private fun session(signedIn: Boolean) =
        FakeSessionRepository(
            isOnboardingCompleted = true,
            user = if (signedIn) user else null,
            isGuest = !signedIn,
        )

    // ---- Home ----

    @Test
    fun `a guest sees the tests without progress and history asks to sign in`() {
        val vm = ExamHomeViewModel(repository, session(signedIn = false))

        val state = vm.uiState.value
        assertEquals(listOf("t1"), state.tests.data?.map { it.id })
        assertFalse(state.isSignedIn)
        assertNull(state.stats)
        assertFalse("stats" in repository.calls)

        vm.onSegmentSelect(ExamSegment.HISTORY)
        assertTrue(repository.historyPages.isEmpty())
    }

    @Test
    fun `a learner gets progress and stats, and history loads page by page`() {
        repository.history =
            AppResult.Success(AttemptPage(listOf(summary("h1")), page = 1, hasNextPage = true))
        val vm = ExamHomeViewModel(repository, session(signedIn = true))
        assertTrue(listOf("testsProgress", "setsProgress", "stats").all { it in repository.calls })
        assertEquals(
            1,
            vm.uiState.value.stats
                ?.testsTotal,
        )

        vm.onSegmentSelect(ExamSegment.HISTORY)
        repository.history =
            AppResult.Success(AttemptPage(listOf(summary("h2")), page = 2, hasNextPage = false))
        vm.onLoadMoreHistory()
        vm.onLoadMoreHistory()

        assertEquals(listOf(1, 2), repository.historyPages)
        assertEquals(
            listOf("h1", "h2"),
            vm.uiState.value.history.items
                .map { it.id },
        )
        assertFalse(vm.uiState.value.history.hasNextPage)
    }

    @Test
    fun `part sets load once per part`() {
        val vm = ExamHomeViewModel(repository, session(signedIn = false))
        vm.onSegmentSelect(ExamSegment.READING)
        vm.onPartSelect(5)
        vm.onSegmentSelect(ExamSegment.LISTENING)
        vm.onSegmentSelect(ExamSegment.READING)

        assertEquals(listOf("sets:5", "sets:1"), repository.calls.filter { it.startsWith("sets:") })
        assertEquals(5, vm.uiState.value.selectedPart)
        assertEquals(
            1,
            vm.uiState.value.selectedSets
                ?.data
                ?.size,
        )
    }

    @Test
    fun `a failed catalogue shows the error and retry loads it`() {
        repository.tests = AppResult.Failure(AppError.Network)
        val vm = ExamHomeViewModel(repository, session(signedIn = false))
        assertEquals(AppError.Network, vm.uiState.value.tests.error)

        repository.tests = AppResult.Success(emptyList())
        vm.onRetryTests()
        assertNull(vm.uiState.value.tests.error)
        assertEquals(emptyList<Any>(), vm.uiState.value.tests.data)
    }

    // ---- Test detail ----

    private fun testDetail(signedIn: Boolean = true) =
        TestDetailViewModel(
            SavedStateHandle(mapOf(ExamTestDestination.ARG_TEST_ID to "t1")),
            repository,
            session(signedIn),
        )

    @Test
    fun `a mock start opens the new attempt`() {
        val vm = testDetail()
        vm.onStartMock()

        assertEquals(
            FakeExamRepository.TestStart(AttemptMode.FULL_TEST, null, restart = false),
            repository.testStarts.single(),
        )
        assertEquals("new", vm.uiState.value.openAttemptId)
        vm.onAttemptOpened()
        assertNull(vm.uiState.value.openAttemptId)
    }

    @Test
    fun `an in-progress attempt can be continued, and a new start replaces it`() {
        repository.activeTest =
            AppResult.Success(ActiveTestAttempt("a7", AttemptMode.FULL_TEST, emptyList(), 10, 200))
        val vm = testDetail()
        assertTrue(vm.uiState.value.hasActive)

        vm.onContinue()
        assertEquals("a7", vm.uiState.value.openAttemptId)
        assertTrue(repository.testStarts.isEmpty())

        vm.onPartToggle(7)
        vm.onSectionToggle(listening = true)
        vm.onStartPractice()
        assertEquals(
            FakeExamRepository.TestStart(
                AttemptMode.PRACTICE,
                listOf(1, 2, 3, 4, 7),
                restart = true,
            ),
            repository.testStarts.single(),
        )
    }

    @Test
    fun `a guest cannot start`() {
        val vm = testDetail(signedIn = false)
        vm.onStartMock()
        assertTrue(repository.testStarts.isEmpty())
        assertEquals(
            "t1",
            vm.uiState.value.detail
                ?.test
                ?.id,
        )
    }

    @Test
    fun `a failed start is shown once`() {
        repository.started = AppResult.Failure(AppError.Server("MEDIA_PRESERVATION_FAILED", 409))
        val vm = testDetail()
        vm.onStartMock()
        assertEquals(
            "MEDIA_PRESERVATION_FAILED",
            (vm.uiState.value.startError as AppError.Server).code,
        )
        assertNull(vm.uiState.value.startingMode)
        vm.onStartErrorShown()
        assertNull(vm.uiState.value.startError)
    }

    // ---- Practice set ----

    private fun practiceSet() =
        PracticeSetViewModel(
            SavedStateHandle(mapOf(ExamSetDestination.ARG_SET_ID to "s1")),
            repository,
            session(true),
        )

    @Test
    fun `a set start sends the fence, the selection and the count`() {
        repository.activeSet = AppResult.Success(ActiveSetAttempt(generation = 4, attemptId = null))
        val vm = practiceSet()
        vm.onSelectionChange(PracticeSelection.RANDOM)
        vm.onCountChange(10)
        vm.onStart()

        assertEquals(
            FakeExamRepository.SetStart(4, PracticeSelection.RANDOM, 10, restart = false),
            repository.setStarts.single(),
        )
        assertEquals("new", vm.uiState.value.openAttemptId)
    }

    @Test
    fun `whole-set selections send no count`() {
        val vm = practiceSet()
        vm.onSelectionChange(PracticeSelection.ALL)
        vm.onStart()
        assertNull(repository.setStarts.single().count)
    }

    @Test
    fun `a stale fence is read again and the start retried once`() {
        repository.setStartQueue +=
            AppResult.Failure(AppError.Server("STALE_START_GENERATION", 409))
        val vm = practiceSet()
        repository.activeSet = AppResult.Success(ActiveSetAttempt(generation = 9, attemptId = null))

        vm.onStart()

        assertEquals(listOf(1L, 9L), repository.setStarts.map { it.generation })
        assertEquals("new", vm.uiState.value.openAttemptId)
    }

    @Test
    fun `mistakes need a wrong answer`() {
        val vm = practiceSet()
        assertFalse(vm.uiState.value.canPracticeMistakes)

        repository.setsProgress =
            AppResult.Success(mapOf("s1" to SetProgress("s1", 20, 10, 7, 3, null)))
        vm.onResume()
        assertTrue(vm.uiState.value.canPracticeMistakes)
    }

    // ---- Result ----

    private fun resultVm(forAssignment: Boolean = false) =
        ExamResultViewModel(
            SavedStateHandle(
                mapOf(
                    ExamResultDestination.ARG_ATTEMPT_ID to "a1",
                    ExamResultDestination.ARG_FOR_ASSIGNMENT to forAssignment,
                ),
            ),
            repository,
        )

    @Test
    fun `the result offers the wrong questions again`() {
        val vm = resultVm()
        assertTrue(vm.uiState.value.canRetakeWrong)

        vm.onRetakeWrong()

        assertEquals(listOf(RetakeScope.WRONG), repository.retakes)
        assertEquals("new", vm.uiState.value.openAttemptId)
    }

    @Test
    fun `the result of a class assignment cannot be retaken from here`() {
        val state = resultVm(forAssignment = true).uiState.value

        assertTrue(state.forAssignment)
        assertFalse(state.canRetakeWrong)
    }

    @Test
    fun `again starts a fresh mock test, or redoes every practice question`() {
        resultVm().onAgain()
        assertEquals(AttemptMode.FULL_TEST, repository.testStarts.single().mode)

        repository.result =
            AppResult.Success(FakeExamRepository.result(mode = AttemptMode.PRACTICE))
        resultVm().onAgain()
        assertEquals(listOf(RetakeScope.ALL), repository.retakes)
    }

    @Test
    fun `a perfect score has nothing to retake`() {
        repository.result =
            AppResult.Success(FakeExamRepository.result(correct = 200, answered = 200))
        assertFalse(resultVm().uiState.value.canRetakeWrong)
    }

    private fun summary(id: String) =
        AttemptSummary(
            id = id,
            mode = AttemptMode.FULL_TEST,
            status = AttemptStatus.COMPLETED,
            title = "Test 1",
            source = testAttempt().source,
            parts = emptyList(),
            startedAtMillis = 0,
            durationSeconds = 0,
            questionCount = 200,
            answered = 200,
            correct = 150,
            listeningScaled = null,
            readingScaled = null,
            totalScaled = 700,
        )
}

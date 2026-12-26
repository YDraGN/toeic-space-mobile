package com.toeicspace.android.feature.classes.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.classes.domain.AssignmentAttempts
import com.toeicspace.android.feature.classes.domain.AssignmentAvailability
import com.toeicspace.android.feature.classes.domain.AssignmentKind
import com.toeicspace.android.feature.classes.domain.FileProblem
import com.toeicspace.android.feature.classes.domain.PickedFile
import com.toeicspace.android.feature.classes.domain.StudentClassStatus
import com.toeicspace.android.feature.classes.navigation.AssignmentDetailDestination
import com.toeicspace.android.feature.classes.presentation.assignment.AssignmentDetailEvent
import com.toeicspace.android.feature.classes.presentation.assignment.AssignmentDetailViewModel
import com.toeicspace.android.feature.classes.presentation.assignment.AssignmentMessage
import com.toeicspace.android.testing.FakeClassAssignmentRepository
import com.toeicspace.android.testing.FakeStudentClassRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.testAssignment
import com.toeicspace.android.testing.testClass
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AssignmentDetailViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeClassAssignmentRepository()
    private val classes = FakeStudentClassRepository()

    private fun viewModel(
        kind: AssignmentKind = AssignmentKind.FILE,
        availability: AssignmentAvailability = AssignmentAvailability.OPEN,
    ): AssignmentDetailViewModel {
        repository.assignments =
            AppResult.Success(listOf(testAssignment("a1", kind, availability)))
        return AssignmentDetailViewModel(
            SavedStateHandle(
                mapOf(
                    AssignmentDetailDestination.ARG_CLASS_ID to "c1",
                    AssignmentDetailDestination.ARG_ASSIGNMENT_ID to "a1",
                ),
            ),
            repository,
            classes,
            clock = { 0L },
        ).also { it.onResume() }
    }

    private fun attempts(
        activeId: String? = null,
        canStart: Boolean = activeId == null,
    ) = AppResult.Success(
        AssignmentAttempts(3, 1, 2, activeId, canResume = activeId != null, canStart = canStart),
    )

    @Test
    fun `an unfinished attempt is resumed, otherwise a new one starts`() =
        runTest {
            repository.attempts = attempts(activeId = "t-old")
            val resuming = viewModel(AssignmentKind.TEST)
            resuming.onTakeAssessment()
            assertEquals(AssignmentDetailEvent.OpenAttempt("t-old"), resuming.events.first())
            assertEquals(0, repository.startCalls)

            repository.attempts = attempts()
            val starting = viewModel(AssignmentKind.TEST)
            starting.onTakeAssessment()
            assertEquals(AssignmentDetailEvent.OpenAttempt("t-new"), starting.events.first())
            assertFalse(starting.uiState.value.isStarting)
        }

    @Test
    fun `a closed test cannot be taken, a refused start says why`() {
        repository.attempts = attempts()
        val closed = viewModel(AssignmentKind.TEST, AssignmentAvailability.CLOSED)
        closed.onTakeAssessment()
        assertEquals(0, repository.startCalls)

        val error = AppError.Server("ASSIGNMENT_ATTEMPT_LIMIT_REACHED", status = 409)
        repository.startResult = AppResult.Failure(error)
        val refused = viewModel(AssignmentKind.TEST)
        repository.attempts = attempts(canStart = false)
        refused.onTakeAssessment()
        assertEquals(AssignmentMessage.Failed(error), refused.uiState.value.message)
        assertFalse(refused.uiState.value.canTakeAssessment)
    }

    @Test
    fun `an uploaded file waits until it is handed in`() {
        val viewModel = viewModel()
        assertFalse(viewModel.uiState.value.canSubmit)

        viewModel.onFilePicked("content://f")
        assertEquals(AssignmentMessage.Uploaded, viewModel.uiState.value.message)
        assertTrue(viewModel.uiState.value.canSubmit)
        assertTrue(repository.submits.isEmpty())

        viewModel.onSubmitClick()
        assertTrue(viewModel.uiState.value.isConfirmingSubmit)
        viewModel.onSubmitConfirm()
        assertEquals(listOf("p1"), repository.submits.single().second)
        assertEquals(AssignmentMessage.Submitted, viewModel.uiState.value.message)
        assertFalse(viewModel.uiState.value.canSubmit)
    }

    @Test
    fun `retrying the same files reuses the request id, other files get a new one`() {
        val viewModel = viewModel()
        viewModel.onFilePicked("content://f")
        repository.submitResult = AppResult.Failure(AppError.ServerUnreachable)
        repeat(2) { viewModel.onSubmitConfirm() }
        viewModel.onFilePicked("content://g")
        viewModel.onSubmitConfirm()

        val ids = repository.submits.map { it.first }
        assertEquals(ids[0], ids[1])
        assertNotEquals(ids[1], ids[2])
        assertFalse(viewModel.uiState.value.isSubmitting)
    }

    @Test
    fun `a file the server would refuse is not uploaded`() {
        val viewModel = viewModel()
        repository.pickedFile = PickedFile("content://f", "app.apk", 10)
        viewModel.onFilePicked("content://f")
        assertEquals(
            AssignmentMessage.InvalidFile(FileProblem.UNSUPPORTED),
            viewModel.uiState.value.message,
        )

        repository.pickedFile = null
        viewModel.onFilePicked("content://f")
        assertEquals(AssignmentMessage.UnreadableFile, viewModel.uiState.value.message)
        assertTrue(repository.uploads.isEmpty())
    }

    @Test
    fun `an upload shows progress, blocks other changes and can be cancelled`() {
        val viewModel = viewModel()
        repository.uploadGate = CompletableDeferred()
        viewModel.onFilePicked("content://f")
        assertEquals(
            0.5f,
            viewModel.uiState.value.upload
                ?.progress,
        )

        val callsBefore = repository.submissionCalls
        viewModel.onResume()
        assertEquals(callsBefore, repository.submissionCalls)

        viewModel.onUploadCancel()
        assertNull(viewModel.uiState.value.upload)
        assertFalse(viewModel.uiState.value.isBusy)
        assertTrue(repository.uploads.isEmpty())
        assertEquals(callsBefore + 1, repository.submissionCalls)
    }

    @Test
    fun `a pending file can be taken out, a file opens through its link`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onFilePicked("content://f")
            viewModel.onFileRemove("p1")
            assertEquals(
                0,
                viewModel.uiState.value.history
                    ?.pendingFiles
                    ?.size,
            )

            viewModel.onFileOpen("f9")
            assertEquals(
                AssignmentDetailEvent.OpenUrl("https://files.test/f9"),
                viewModel.events.first(),
            )
        }

    @Test
    fun `work the teacher took back leaves the screen`() {
        val viewModel = viewModel()
        repository.assignments = AppResult.Success(emptyList())
        viewModel.onRefresh()

        assertNull(viewModel.uiState.value.assignment)
        assertTrue(viewModel.uiState.value.isNotFound)
        assertFalse(viewModel.uiState.value.isRefreshing)
    }

    @Test
    fun `a test of a paused class is listed as open but cannot be taken`() {
        classes.detail = AppResult.Success(testClass("c1", StudentClassStatus.PAUSED))
        repository.attempts = attempts(canStart = false)

        val state = viewModel(AssignmentKind.TEST).uiState.value

        assertTrue(state.isClassPaused)
        assertFalse(state.canTakeAssessment)
    }
}

package com.toeicspace.android.feature.profile.presentation.teacher

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.feature.auth.domain.FieldError
import com.toeicspace.android.feature.profile.domain.TeacherApplicationStatus
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.FakeTeacherApplicationRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.TestUser
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TeacherApplicationViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeTeacherApplicationRepository()
    private val session = FakeSessionRepository(user = TestUser)
    private val savedState = SavedStateHandle()

    private fun viewModel() = TeacherApplicationViewModel(savedState, repository, session)

    private fun answer(
        status: TeacherApplicationStatus?,
        isOpen: Boolean = true,
        isTeacher: Boolean = false,
    ) {
        repository.application =
            repository.application.copy(status = status, isOpen = isOpen, isTeacher = isTeacher)
    }

    private fun stage() = viewModel().uiState.value.stage

    @Test
    fun `the form is offered to who never applied and to who was rejected`() {
        assertEquals(TeacherApplicationStage.FORM, stage())

        answer(TeacherApplicationStatus.REJECTED)
        assertEquals(TeacherApplicationStage.FORM, stage())

        answer(TeacherApplicationStatus.REJECTED, isOpen = false)
        assertEquals(TeacherApplicationStage.CLOSED, stage())
    }

    @Test
    fun `a waiting application is followed even while applications are closed`() {
        answer(TeacherApplicationStatus.PENDING, isOpen = false)

        assertEquals(TeacherApplicationStage.PENDING, stage())
    }

    @Test
    fun `an approval asks to sign in again until the session has the new role`() {
        answer(TeacherApplicationStatus.APPROVED, isTeacher = true)
        val viewModel = viewModel()
        assertEquals(TeacherApplicationStage.ROLE_CHANGED, viewModel.uiState.value.stage)

        viewModel.onSignInAgain()
        assertTrue(viewModel.uiState.value.isSessionEnded)

        session.signIn(TestUser.copy(role = UserRole.Teacher))
        assertEquals(TeacherApplicationStage.TEACHER, stage())
    }

    @Test
    fun `a failed load is an error, never the form, and can be retried`() {
        repository.loadError = AppError.ServerUnreachable
        val viewModel = viewModel()
        assertNull(viewModel.uiState.value.stage)
        assertEquals(AppError.ServerUnreachable, viewModel.uiState.value.loadError)

        repository.loadError = null
        viewModel.onRefresh()

        assertEquals(TeacherApplicationStage.FORM, viewModel.uiState.value.stage)
        assertNull(viewModel.uiState.value.loadError)
    }

    @Test
    fun `a failed refresh keeps the last answer, unless the account lost access`() {
        answer(TeacherApplicationStatus.PENDING)
        val viewModel = viewModel()

        repository.loadError = AppError.Network
        viewModel.onRefresh()
        assertEquals(TeacherApplicationStage.PENDING, viewModel.uiState.value.stage)
        assertEquals(AppError.Network, viewModel.uiState.value.loadError)

        repository.loadError = AppError.Server(code = null, status = 403)
        viewModel.onRefresh()
        assertNull(viewModel.uiState.value.stage)
    }

    @Test
    fun `a blank or too long statement is never sent`() {
        val viewModel = viewModel()

        viewModel.onStatementChange("  \n ")
        assertNull(viewModel.uiState.value.statementError)
        viewModel.onSubmit()
        assertEquals(FieldError.Required, viewModel.uiState.value.statementError)

        viewModel.onStatementChange("a".repeat(1501))
        assertEquals(FieldError.TooLong, viewModel.uiState.value.statementError)
        viewModel.onSubmit()
        assertTrue(repository.statements.isEmpty())

        // Spaces around the text do not count.
        viewModel.onStatementChange(" " + "a".repeat(1500) + "\n")
        assertNull(viewModel.uiState.value.statementError)
        viewModel.onSubmit()
        assertEquals(1, repository.statements.size)
    }

    @Test
    fun `the application is sent once and then waits, even when the refresh fails`() {
        val viewModel = viewModel()
        viewModel.onStatementChange("My experience")
        val gate = CompletableDeferred<Unit>()
        repository.applyGate = gate

        viewModel.onSubmit()
        viewModel.onSubmit()
        viewModel.onStatementChange("changed while sending")
        assertTrue(viewModel.uiState.value.isSubmitting)

        repository.loadError = AppError.ServerUnreachable
        gate.complete(Unit)

        val state = viewModel.uiState.value
        assertEquals(listOf("My experience"), repository.statements)
        assertEquals(TeacherApplicationStage.PENDING, state.stage)
        assertNull(state.loadError)
        assertEquals("", state.statement)
        assertEquals("", viewModel().uiState.value.statement)
    }

    @Test
    fun `an answer from before the submit does not bring the form back`() {
        val viewModel = viewModel()
        viewModel.onStatementChange("My experience")
        val staleLoad = CompletableDeferred<Unit>()
        repository.loadGate = staleLoad
        viewModel.onRefresh()
        repository.loadGate = null
        repository.applyGate = CompletableDeferred()

        viewModel.onSubmit()
        answer(TeacherApplicationStatus.PENDING)
        repository.applyGate?.complete(Unit)
        staleLoad.complete(Unit)

        assertEquals(TeacherApplicationStage.PENDING, viewModel.uiState.value.stage)
        assertFalse(viewModel.uiState.value.isRefreshing)
    }

    @Test
    fun `a failed submit keeps the text, also for a recreated screen`() {
        val viewModel = viewModel()
        viewModel.onStatementChange("My experience")
        repository.applyError = AppError.Network
        viewModel.onSubmit()

        val state = viewModel.uiState.value
        assertEquals(AppError.Network, state.submitError)
        assertFalse(state.isSubmitting)
        assertEquals("My experience", state.statement)
        assertEquals("My experience", viewModel().uiState.value.statement)

        repository.applyError = null
        viewModel.onSubmit()
        assertEquals(2, repository.statements.size)
        assertEquals("My experience", repository.statements.last())
    }

    @Test
    fun `when the server refuses, the page shows where the application really stands`() {
        val viewModel = viewModel()
        viewModel.onStatementChange("My experience")
        repository.applyError = AppError.Server(code = "ALREADY_PENDING", status = 409)
        answer(TeacherApplicationStatus.PENDING)

        viewModel.onSubmit()

        assertEquals(TeacherApplicationStage.PENDING, viewModel.uiState.value.stage)
    }
}

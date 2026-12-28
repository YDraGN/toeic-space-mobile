package com.toeicspace.android.feature.profile.presentation.teacher

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.feature.auth.domain.FieldError
import com.toeicspace.android.feature.profile.domain.TeacherApplication
import com.toeicspace.android.feature.profile.domain.TeacherApplicationRepository
import com.toeicspace.android.feature.profile.domain.TeacherApplicationStatus
import com.toeicspace.android.feature.profile.domain.TeacherStatementValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What the page is about right now; the same order of checks as the web. */
enum class TeacherApplicationStage {
    /** The server gave the account another role, which this session only gets by signing in again. */
    ROLE_CHANGED,
    PENDING,
    TEACHER,
    CLOSED,
    FORM,
}

data class TeacherApplicationUiState(
    /** Null until the first answer. */
    val application: TeacherApplication? = null,
    /** The role in the session; null until it has been read. */
    val role: UserRole? = null,
    val isSessionEnded: Boolean = false,
    val isRefreshing: Boolean = false,
    val loadError: AppError? = null,
    val statement: String = "",
    val statementError: FieldError? = null,
    val isSubmitting: Boolean = false,
    val submitError: AppError? = null,
) {
    /** Null while there is nothing to show yet: still loading, or [loadError]. */
    val stage: TeacherApplicationStage?
        get() =
            when {
                application == null || role == null -> null
                application.isTeacher != (role == UserRole.Teacher) ->
                    TeacherApplicationStage.ROLE_CHANGED
                application.status == TeacherApplicationStatus.PENDING ->
                    TeacherApplicationStage.PENDING
                application.isTeacher -> TeacherApplicationStage.TEACHER
                !application.isOpen -> TeacherApplicationStage.CLOSED
                else -> TeacherApplicationStage.FORM
            }

    /** Counted the way the server does, without the spaces around the text. */
    val statementLength: Int get() = statement.trim().length
}

@HiltViewModel
class TeacherApplicationViewModel
    @Inject
    constructor(
        private val savedStateHandle: SavedStateHandle,
        private val repository: TeacherApplicationRepository,
        private val sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val _uiState =
            MutableStateFlow(
                TeacherApplicationUiState(statement = savedStateHandle[KEY_STATEMENT] ?: ""),
            )
        val uiState: StateFlow<TeacherApplicationUiState> = _uiState.asStateFlow()

        private var loadJob: Job? = null

        init {
            viewModelScope.launch {
                sessionRepository.session.filterIsInstance<SessionState.Ready>().collect { ready ->
                    _uiState.update {
                        it.copy(
                            role = ready.user?.role ?: it.role,
                            isSessionEnded = ready.user == null,
                        )
                    }
                }
            }
            load()
        }

        /** Back on the page: the application may have been reviewed meanwhile. */
        fun onResume() {
            if (loadJob?.isActive != true) onRefresh()
        }

        fun onRefresh() {
            if (!_uiState.value.isSubmitting) load()
        }

        fun onStatementChange(text: String) {
            if (_uiState.value.isSubmitting) return
            savedStateHandle[KEY_STATEMENT] = text
            _uiState.update {
                it.copy(
                    statement = text,
                    // An empty field is only pointed out on submit.
                    statementError =
                        TeacherStatementValidator.validate(text)?.takeIf { error ->
                            error == FieldError.TooLong
                        },
                    submitError = null,
                )
            }
        }

        fun onSubmit() {
            val state = _uiState.value
            if (state.isSubmitting || state.stage != TeacherApplicationStage.FORM) return
            val invalid = TeacherStatementValidator.validate(state.statement)
            if (invalid != null) {
                _uiState.update { it.copy(statementError = invalid) }
                return
            }
            // An answer from before the application was sent would bring the form back.
            loadJob?.cancel()
            _uiState.update {
                it.copy(isSubmitting = true, submitError = null, isRefreshing = false)
            }
            viewModelScope.launch {
                when (val result = repository.apply(state.statement)) {
                    is AppResult.Success -> onSubmitted()
                    is AppResult.Failure -> onSubmitFailed(result.error)
                }
            }
        }

        /** The new role only comes with a new session. */
        fun onSignInAgain() {
            viewModelScope.launch { sessionRepository.signOut() }
        }

        private fun onSubmitted() {
            savedStateHandle[KEY_STATEMENT] = ""
            _uiState.update {
                it.copy(
                    isSubmitting = false,
                    statement = "",
                    statementError = null,
                    // Known already, so a failed refresh cannot offer the form again.
                    application =
                        it.application?.copy(
                            status = TeacherApplicationStatus.PENDING,
                            reviewNote = null,
                            submittedAt = null,
                        ),
                )
            }
            load(isQuiet = true)
        }

        private fun onSubmitFailed(error: AppError) {
            _uiState.update { it.copy(isSubmitting = false, submitError = error) }
            // Without a connection nothing was sent. Otherwise the server knows better: it may have
            // stopped taking applications, or taken this one although its answer got lost.
            if (error != AppError.Network) load(isQuiet = true)
        }

        /** [isQuiet]: a failure is not shown, because the page already says what matters. */
        private fun load(isQuiet: Boolean = false) {
            loadJob?.cancel()
            _uiState.update {
                it.copy(
                    isRefreshing = it.application != null,
                    loadError = if (isQuiet) it.loadError else null,
                )
            }
            loadJob =
                viewModelScope.launch {
                    val result = repository.getMyApplication()
                    _uiState.update {
                        val loaded = it.copy(isRefreshing = false)
                        when (result) {
                            is AppResult.Success ->
                                loaded.copy(application = result.data, loadError = null)
                            is AppResult.Failure ->
                                when {
                                    // No longer allowed here, so the old answer is wrong.
                                    result.error.isForbidden ->
                                        loaded.copy(application = null, loadError = result.error)
                                    isQuiet -> loaded
                                    else -> loaded.copy(loadError = result.error)
                                }
                        }
                    }
                }
        }

        private companion object {
            const val KEY_STATEMENT = "teacherStatement"
        }
    }

private const val HTTP_FORBIDDEN = 403

internal val AppError.isForbidden: Boolean
    get() = this is AppError.Server && status == HTTP_FORBIDDEN

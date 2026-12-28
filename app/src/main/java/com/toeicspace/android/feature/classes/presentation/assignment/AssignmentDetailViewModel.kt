package com.toeicspace.android.feature.classes.presentation.assignment

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.Clock
import com.toeicspace.android.feature.classes.domain.AssignmentAttempts
import com.toeicspace.android.feature.classes.domain.AssignmentAvailability
import com.toeicspace.android.feature.classes.domain.AssignmentFeedback
import com.toeicspace.android.feature.classes.domain.AssignmentFile
import com.toeicspace.android.feature.classes.domain.AssignmentKind
import com.toeicspace.android.feature.classes.domain.AssignmentLimits
import com.toeicspace.android.feature.classes.domain.ClassAssignment
import com.toeicspace.android.feature.classes.domain.ClassAssignmentRepository
import com.toeicspace.android.feature.classes.domain.FileProblem
import com.toeicspace.android.feature.classes.domain.StudentClassRepository
import com.toeicspace.android.feature.classes.domain.SubmissionHistory
import com.toeicspace.android.feature.classes.domain.isPaused
import com.toeicspace.android.feature.classes.domain.problem
import com.toeicspace.android.feature.classes.navigation.AssignmentDetailDestination
import com.toeicspace.android.feature.classes.presentation.components.UploadUiState
import com.toeicspace.android.feature.classes.presentation.components.isNotFound
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

/** One-shot texts for the snackbar. */
sealed interface AssignmentMessage {
    data object Uploaded : AssignmentMessage

    data object Submitted : AssignmentMessage

    data object UnreadableFile : AssignmentMessage

    data object CannotOpenFile : AssignmentMessage

    data class InvalidFile(
        val problem: FileProblem,
    ) : AssignmentMessage

    data class Failed(
        val error: AppError,
    ) : AssignmentMessage
}

data class AssignmentDetailUiState(
    val assignment: ClassAssignment? = null,
    val now: Instant = Instant.EPOCH,
    val isClassPaused: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    val attachments: List<AssignmentFile>? = null,
    val attachmentsFailed: Boolean = false,
    /** Tests and practice sets. */
    val attempts: AssignmentAttempts? = null,
    val feedback: AssignmentFeedback? = null,
    /** File assignments. */
    val history: SubmissionHistory? = null,
    /** [attempts] or [history] could not be loaded. */
    val workError: AppError? = null,
    val upload: UploadUiState? = null,
    val removingFileId: String? = null,
    val openingFileId: String? = null,
    val isConfirmingSubmit: Boolean = false,
    val isSubmitting: Boolean = false,
    val isStarting: Boolean = false,
    val message: AssignmentMessage? = null,
) {
    val isNotFound: Boolean get() = error?.isNotFound == true

    /** The files or attempts are being changed, so nothing else may change them. */
    val isBusy: Boolean
        get() = upload != null || removingFileId != null || isSubmitting || isStarting

    val canTakeAssessment: Boolean
        get() =
            attempts?.let { it.canStart || it.canResume } == true &&
                assignment?.availability == AssignmentAvailability.OPEN

    val canAddFile: Boolean
        get() =
            history?.let {
                it.canUpload && it.pendingFiles.size < AssignmentLimits.MAX_FILES
            } == true

    val canSubmit: Boolean
        get() =
            history?.let {
                it.canSubmit && it.pendingFiles.size in 1..AssignmentLimits.MAX_FILES
            } == true
}

sealed interface AssignmentDetailEvent {
    data class OpenUrl(
        val url: String,
    ) : AssignmentDetailEvent

    data class OpenAttempt(
        val attemptId: String,
    ) : AssignmentDetailEvent
}

@HiltViewModel
class AssignmentDetailViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: ClassAssignmentRepository,
        private val classRepository: StudentClassRepository,
        private val clock: Clock,
    ) : ViewModel() {
        private val classId: String =
            checkNotNull(savedStateHandle[AssignmentDetailDestination.ARG_CLASS_ID])
        private val assignmentId: String =
            checkNotNull(savedStateHandle[AssignmentDetailDestination.ARG_ASSIGNMENT_ID])

        private val _uiState = MutableStateFlow(AssignmentDetailUiState())
        val uiState: StateFlow<AssignmentDetailUiState> = _uiState.asStateFlow()

        private val _events = Channel<AssignmentDetailEvent>(Channel.BUFFERED)
        val events: Flow<AssignmentDetailEvent> = _events.receiveAsFlow()

        private var loadJob: Job? = null
        private var uploadJob: Job? = null

        /** Files of the last hand-in try and its id: a retry of the same files counts only once. */
        private var submitRequest: Pair<Set<String>, String>? = null

        /** Also refreshes on the way back from the exam player. */
        fun onResume() {
            if (!_uiState.value.isBusy) load()
        }

        fun onRefresh() {
            if (_uiState.value.isBusy) return
            _uiState.update { it.copy(isRefreshing = true) }
            load()
        }

        fun onRetry() {
            _uiState.update { it.copy(isLoading = it.assignment == null, workError = null) }
            load()
        }

        fun onMessageShown() = _uiState.update { it.copy(message = null) }

        fun onFileNotOpened() =
            _uiState.update { it.copy(message = AssignmentMessage.CannotOpenFile) }

        // region Tests and practice sets

        fun onTakeAssessment() {
            val state = _uiState.value
            val attempts = state.attempts ?: return
            if (state.isBusy || !state.canTakeAssessment) return
            val activeId = attempts.activeAttemptId
            if (attempts.canResume && activeId != null) {
                viewModelScope.launch { _events.send(AssignmentDetailEvent.OpenAttempt(activeId)) }
                return
            }
            _uiState.update { it.copy(isStarting = true) }
            viewModelScope.launch {
                val result = repository.startAttempt(classId, assignmentId)
                _uiState.update { it.copy(isStarting = false) }
                when (result) {
                    is AppResult.Success ->
                        _events.send(AssignmentDetailEvent.OpenAttempt(result.data))
                    is AppResult.Failure -> {
                        fail(result.error)
                        // Closed or out of turns meanwhile: show the page as it is now.
                        load()
                    }
                }
            }
        }

        // endregion

        // region Files

        fun onFileOpen(fileId: String) {
            if (_uiState.value.openingFileId != null) return
            _uiState.update { it.copy(openingFileId = fileId) }
            viewModelScope.launch {
                val result = repository.getDownloadUrl(classId, assignmentId, fileId)
                _uiState.update { it.copy(openingFileId = null) }
                when (result) {
                    is AppResult.Success ->
                        _events.send(AssignmentDetailEvent.OpenUrl(result.data))
                    is AppResult.Failure -> fail(result.error)
                }
            }
        }

        fun onFilePicked(uri: String) {
            val state = _uiState.value
            if (state.isBusy || !state.canAddFile) return
            loadJob?.cancel()
            _uiState.update {
                it.copy(upload = UploadUiState(fileName = ""), isRefreshing = false)
            }
            uploadJob =
                viewModelScope.launch {
                    val message = upload(uri)
                    _uiState.update { it.copy(upload = null, message = message) }
                    loadHistory()
                }
        }

        private suspend fun upload(uri: String): AssignmentMessage {
            val file = repository.describeFile(uri) ?: return AssignmentMessage.UnreadableFile
            file.problem()?.let { return AssignmentMessage.InvalidFile(it) }
            _uiState.update { it.copy(upload = UploadUiState(file.name)) }
            val result =
                repository.uploadFile(classId, assignmentId, file) { progress ->
                    _uiState.update { it.copy(upload = it.upload?.copy(progress = progress)) }
                }
            return when (result) {
                is AppResult.Success -> AssignmentMessage.Uploaded
                is AppResult.Failure -> AssignmentMessage.Failed(result.error)
            }
        }

        fun onUploadCancel() {
            uploadJob?.cancel()
            _uiState.update { it.copy(upload = null) }
            // The server may have received the whole file just before.
            viewModelScope.launch { loadHistory() }
        }

        fun onFileRemove(fileId: String) {
            if (_uiState.value.isBusy) return
            _uiState.update { it.copy(removingFileId = fileId) }
            viewModelScope.launch {
                val result = repository.removeFile(classId, assignmentId, fileId)
                if (result is AppResult.Failure) fail(result.error)
                loadHistory()
                _uiState.update { it.copy(removingFileId = null) }
            }
        }

        fun onSubmitClick() {
            val state = _uiState.value
            if (!state.isBusy && state.canSubmit) {
                _uiState.update { it.copy(isConfirmingSubmit = true) }
            }
        }

        fun onSubmitDismiss() = _uiState.update { it.copy(isConfirmingSubmit = false) }

        fun onSubmitConfirm() {
            val state = _uiState.value
            val fileIds =
                state.history
                    ?.pendingFiles
                    ?.map { it.id }
                    .orEmpty()
            _uiState.update { it.copy(isConfirmingSubmit = false) }
            if (state.isBusy || !state.canSubmit) return
            val request =
                submitRequest?.takeIf { it.first == fileIds.toSet() }
                    ?: (fileIds.toSet() to UUID.randomUUID().toString())
            submitRequest = request
            _uiState.update { it.copy(isSubmitting = true) }
            viewModelScope.launch {
                when (
                    val result =
                        repository.submit(classId, assignmentId, request.second, fileIds)
                ) {
                    is AppResult.Success -> {
                        submitRequest = null
                        _uiState.update { it.copy(message = AssignmentMessage.Submitted) }
                    }
                    is AppResult.Failure -> fail(result.error)
                }
                loadHistory()
                _uiState.update { it.copy(isSubmitting = false) }
            }
        }

        // endregion

        private fun fail(error: AppError) =
            _uiState.update { it.copy(message = AssignmentMessage.Failed(error)) }

        private fun load() {
            loadJob?.cancel()
            loadJob =
                viewModelScope.launch {
                    // Classroom lists work of a paused class as open, but accepts none of it.
                    launch {
                        val isPaused = classRepository.isPaused(classId)
                        _uiState.update { it.copy(isClassPaused = isPaused) }
                    }
                    val result = repository.getAssignment(classId, assignmentId)
                    _uiState.update {
                        val loaded =
                            it.copy(
                                now = Instant.ofEpochMilli(clock.nowMillis()),
                                isLoading = false,
                            )
                        when (result) {
                            is AppResult.Success ->
                                loaded.copy(assignment = result.data, error = null)
                            is AppResult.Failure ->
                                loaded.copy(
                                    // Work taken back by the teacher must not stay on screen.
                                    assignment =
                                        it.assignment.takeUnless { result.error.isNotFound },
                                    error = result.error,
                                )
                        }
                    }
                    if (result is AppResult.Success) loadWork(result.data.kind)
                    _uiState.update { it.copy(isRefreshing = false) }
                }
        }

        private suspend fun loadWork(kind: AssignmentKind) =
            coroutineScope {
                launch { loadAttachments() }
                if (kind == AssignmentKind.FILE) {
                    launch { loadHistory() }
                } else {
                    launch { loadAttempts() }
                    launch { loadFeedback() }
                }
            }

        private suspend fun loadAttachments() {
            val result = repository.getAttachments(classId, assignmentId)
            _uiState.update {
                when (result) {
                    is AppResult.Success ->
                        it.copy(attachments = result.data, attachmentsFailed = false)
                    is AppResult.Failure -> it.copy(attachmentsFailed = true)
                }
            }
        }

        private suspend fun loadHistory() {
            val result = repository.getSubmissions(classId, assignmentId)
            _uiState.update {
                when (result) {
                    is AppResult.Success -> it.copy(history = result.data, workError = null)
                    is AppResult.Failure -> it.copy(workError = result.error)
                }
            }
        }

        private suspend fun loadAttempts() {
            val result = repository.getAttempts(classId, assignmentId)
            _uiState.update {
                when (result) {
                    is AppResult.Success -> it.copy(attempts = result.data, workError = null)
                    is AppResult.Failure -> it.copy(workError = result.error)
                }
            }
        }

        /** Optional: without it the page simply shows no comment. */
        private suspend fun loadFeedback() {
            val result = repository.getFeedback(classId, assignmentId)
            if (result is AppResult.Success) _uiState.update { it.copy(feedback = result.data) }
        }
    }

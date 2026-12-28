package com.toeicspace.android.feature.classes.presentation.posts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.classes.domain.AssignmentFile
import com.toeicspace.android.feature.classes.domain.ClassPostRepository
import com.toeicspace.android.feature.classes.domain.PostLimits
import com.toeicspace.android.feature.classes.domain.postProblem
import com.toeicspace.android.feature.classes.navigation.PostEditorDestination
import com.toeicspace.android.feature.classes.presentation.components.UploadUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PostEditorUiState(
    /** Editing keeps the files of the post: the server only takes files with a new one. */
    val isEditing: Boolean = false,
    val title: String = "",
    val content: String = "",
    val files: List<AssignmentFile> = emptyList(),
    val upload: UploadUiState? = null,
    /** The post to edit is still being read. */
    val isLoading: Boolean = false,
    val error: AppError? = null,
    val isSaving: Boolean = false,
    val isConfirmingDiscard: Boolean = false,
    /** What was there before the student changed anything. */
    val savedTitle: String = "",
    val savedContent: String = "",
    val message: PostMessage? = null,
) {
    val isTitleAllowed: Boolean
        get() = title.length <= PostLimits.MAX_TITLE && PostLimits.isAllowedText(title)

    val isContentAllowed: Boolean
        get() = content.length <= PostLimits.MAX_CONTENT && PostLimits.isAllowedText(content)

    val isChanged: Boolean
        get() =
            title != savedTitle ||
                content != savedContent ||
                upload != null ||
                (!isEditing && files.isNotEmpty())

    val canAddFile: Boolean
        get() = !isEditing && !isSaving && upload == null && files.size < PostLimits.MAX_FILES

    val canSave: Boolean
        get() =
            isChanged &&
                !isLoading &&
                !isSaving &&
                upload == null &&
                error == null &&
                isTitleAllowed &&
                isContentAllowed &&
                (content.isNotBlank() || files.isNotEmpty())
}

@HiltViewModel
class PostEditorViewModel
    @Inject
    constructor(
        private val savedStateHandle: SavedStateHandle,
        private val repository: ClassPostRepository,
    ) : ViewModel() {
        private val classId: String =
            checkNotNull(savedStateHandle[PostEditorDestination.ARG_CLASS_ID])
        private val postId: String? = savedStateHandle[PostEditorDestination.ARG_POST_ID]

        private val _uiState =
            MutableStateFlow(
                PostEditorUiState(
                    isEditing = postId != null,
                    isLoading = postId != null,
                    title = savedStateHandle[KEY_TITLE] ?: "",
                    content = savedStateHandle[KEY_CONTENT] ?: "",
                ),
            )
        val uiState: StateFlow<PostEditorUiState> = _uiState.asStateFlow()

        private val _closed = Channel<Unit>(Channel.BUFFERED)

        /** Saved, or given up: leave the page. */
        val closed: Flow<Unit> = _closed.receiveAsFlow()

        private var uploadJob: Job? = null

        init {
            if (postId != null) loadPost(postId)
        }

        fun onRetry() {
            if (postId == null) return
            _uiState.update { it.copy(isLoading = true, error = null) }
            loadPost(postId)
        }

        fun onTitleChange(text: String) {
            savedStateHandle[KEY_TITLE] = text
            _uiState.update { it.copy(title = text) }
        }

        fun onContentChange(text: String) {
            savedStateHandle[KEY_CONTENT] = text
            _uiState.update { it.copy(content = text) }
        }

        fun onMessageShown() = _uiState.update { it.copy(message = null) }

        fun onFilePicked(uri: String) {
            if (!_uiState.value.canAddFile) return
            _uiState.update { it.copy(upload = UploadUiState(fileName = "")) }
            uploadJob =
                viewModelScope.launch {
                    val message = upload(uri)
                    _uiState.update { it.copy(upload = null, message = message) }
                }
        }

        /** Null when the file is in. */
        private suspend fun upload(uri: String): PostMessage? {
            val file = repository.describeFile(uri) ?: return PostMessage.UnreadableFile
            file.postProblem()?.let { return PostMessage.InvalidFile(it) }
            _uiState.update { it.copy(upload = UploadUiState(file.name)) }
            val result =
                repository.uploadFile(classId, file) { progress ->
                    _uiState.update { it.copy(upload = it.upload?.copy(progress = progress)) }
                }
            return when (result) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(files = it.files + result.data) }
                    null
                }
                is AppResult.Failure -> PostMessage.Failed(result.error)
            }
        }

        fun onUploadCancel() {
            uploadJob?.cancel()
            _uiState.update { it.copy(upload = null) }
        }

        fun onFileRemove(fileId: String) {
            if (_uiState.value.isSaving) return
            _uiState.update { state ->
                state.copy(files = state.files.filterNot { it.id == fileId })
            }
            // Not worth waiting for: the server clears unused files after a day anyway.
            viewModelScope.launch { repository.discardFile(classId, fileId) }
        }

        fun onSave() {
            val state = _uiState.value
            if (!state.canSave) return
            _uiState.update { it.copy(isSaving = true) }
            viewModelScope.launch {
                val result =
                    if (postId == null) {
                        val fileIds = state.files.map { it.id }
                        repository.createPost(classId, state.title, state.content, fileIds)
                    } else {
                        repository.updatePost(classId, postId, state.title, state.content)
                    }
                when (result) {
                    is AppResult.Success -> _closed.send(Unit)
                    is AppResult.Failure ->
                        _uiState.update {
                            it.copy(isSaving = false, message = PostMessage.Failed(result.error))
                        }
                }
            }
        }

        fun onCloseClick() {
            val state = _uiState.value
            when {
                state.isSaving -> Unit
                state.isChanged && !state.isLoading ->
                    _uiState.update { it.copy(isConfirmingDiscard = true) }
                else -> close()
            }
        }

        fun onDiscardDismiss() = _uiState.update { it.copy(isConfirmingDiscard = false) }

        fun onDiscardConfirm() {
            onDiscardDismiss()
            uploadJob?.cancel()
            close()
        }

        private fun close() {
            viewModelScope.launch { _closed.send(Unit) }
        }

        private fun loadPost(postId: String) {
            viewModelScope.launch {
                when (val result = repository.getPost(classId, postId)) {
                    is AppResult.Failure ->
                        _uiState.update { it.copy(isLoading = false, error = result.error) }
                    is AppResult.Success -> {
                        val post = result.data
                        val title = post.title.orEmpty()
                        // Text typed before the system closed the app wins over the saved one.
                        val typedTitle = savedStateHandle.get<String>(KEY_TITLE)
                        val typedContent = savedStateHandle.get<String>(KEY_CONTENT)
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                title = typedTitle ?: title,
                                content = typedContent ?: post.content,
                                savedTitle = title,
                                savedContent = post.content,
                                files = post.attachments,
                            )
                        }
                    }
                }
            }
        }

        private companion object {
            const val KEY_TITLE = "postTitle"
            const val KEY_CONTENT = "postContent"
        }
    }

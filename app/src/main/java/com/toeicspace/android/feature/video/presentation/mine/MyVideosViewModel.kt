package com.toeicspace.android.feature.video.presentation.mine

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.AuthUser
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.video.domain.DuplicateShare
import com.toeicspace.android.feature.video.domain.VideoRepository
import com.toeicspace.android.feature.video.domain.WatchProgress
import com.toeicspace.android.feature.video.domain.WatchedVideo
import com.toeicspace.android.feature.video.domain.youTubeVideoId
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The server rejects longer links. */
internal const val MAX_LINK_LENGTH = 500
internal const val CODE_WATCHED_VIDEO_NOT_FOUND = "WATCHED_VIDEO_NOT_FOUND"

enum class MyVideosTab { MINE, SHARED }

sealed interface MyVideosDialog {
    val video: WatchedVideo

    data class Remove(
        override val video: WatchedVideo,
    ) : MyVideosDialog

    /** Sharing shows the learner's name to others, so it is confirmed first. */
    data class Share(
        override val video: WatchedVideo,
    ) : MyVideosDialog
}

sealed interface MyVideosMessage {
    data object Removed : MyVideosMessage

    data object RemoveFailed : MyVideosMessage

    data object Shared : MyVideosMessage

    data object ShareStopped : MyVideosMessage

    data object ShareFailed : MyVideosMessage

    data class AlreadyShared(
        val duplicate: DuplicateShare,
    ) : MyVideosMessage
}

data class MyVideosUiState(
    /** Null until the session is known. */
    val isSignedIn: Boolean? = null,
    val tab: MyVideosTab = MyVideosTab.MINE,
    val mine: List<WatchedVideo> = emptyList(),
    val shared: List<WatchedVideo> = emptyList(),
    /** By YouTube id. */
    val progress: Map<String, WatchProgress> = emptyMap(),
    /** The lists are right but the watch progress could not be loaded. */
    val isProgressMissing: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    /** A reload failed while the lists were on screen; they stay, with a banner. */
    val refreshError: AppError? = null,
    val link: String = "",
    val isLinkInvalid: Boolean = false,
    val dialog: MyVideosDialog? = null,
    /** List entries with a change on its way to the server. */
    val saving: Set<String> = emptySet(),
    val message: MyVideosMessage? = null,
) {
    val videos: List<WatchedVideo> get() = if (tab == MyVideosTab.MINE) mine else shared
}

@HiltViewModel
class MyVideosViewModel
    @Inject
    constructor(
        private val videoRepository: VideoRepository,
        sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(MyVideosUiState())
        val uiState: StateFlow<MyVideosUiState> = _uiState.asStateFlow()

        private var user: AuthUser? = null
        private var loadJob: Job? = null

        /** The pasted link that was opened: the field is emptied once its video is in the list. */
        private var openedLink: String? = null

        /** Saved since the last load began: newer than what that load brings. */
        private val freshProgress = mutableMapOf<String, WatchProgress>()

        init {
            viewModelScope.launch {
                sessionRepository.session
                    .filterIsInstance<SessionState.Ready>()
                    .distinctUntilChangedBy { it.user?.id }
                    .collect { session ->
                        loadJob?.cancel()
                        user = session.user
                        _uiState.value =
                            MyVideosUiState(
                                isSignedIn = session.isSignedIn,
                                isLoading = session.isSignedIn,
                            )
                        if (session.isSignedIn) load()
                    }
            }
            viewModelScope.launch {
                videoRepository.savedProgress.collect { saved ->
                    freshProgress[saved.videoId] = saved
                    _uiState.update { it.copy(progress = it.progress + (saved.videoId to saved)) }
                }
            }
        }

        fun onRetry() {
            _uiState.update { it.copy(isLoading = true, error = null) }
            load()
        }

        fun onRefresh() {
            // A list fetched while a change is being saved could bring the old value back.
            if (_uiState.value.isLoading || _uiState.value.saving.isNotEmpty()) return
            _uiState.update { it.copy(isRefreshing = true) }
            load()
        }

        /** Back from a video: it is now first in the list. */
        fun onResume() {
            val state = _uiState.value
            val canReload = state.isSignedIn == true && !state.isLoading && state.saving.isEmpty()
            if (canReload && state.error == null) load()
        }

        fun onTabSelect(tab: MyVideosTab) = _uiState.update { it.copy(tab = tab) }

        fun onLinkChange(link: String) =
            _uiState.update { it.copy(link = link.take(MAX_LINK_LENGTH), isLinkInvalid = false) }

        /** The video of the pasted link, for the watch page to open; null (and an error) when it has none. */
        fun onLinkSubmit(): String? {
            val link = _uiState.value.link
            val videoId = youTubeVideoId(link)
            if (videoId == null) {
                _uiState.update { it.copy(isLinkInvalid = true) }
            } else {
                openedLink = link
            }
            return videoId
        }

        fun onRemoveClick(video: WatchedVideo) =
            _uiState.update { it.copy(dialog = MyVideosDialog.Remove(video)) }

        fun onShareClick(video: WatchedVideo) {
            if (video.isPublic) {
                setPublic(video, isPublic = false)
            } else {
                _uiState.update { it.copy(dialog = MyVideosDialog.Share(video)) }
            }
        }

        fun onDialogDismiss() = _uiState.update { it.copy(dialog = null) }

        fun onDialogConfirm() {
            val dialog = _uiState.value.dialog ?: return
            onDialogDismiss()
            when (dialog) {
                is MyVideosDialog.Remove -> remove(dialog.video)
                is MyVideosDialog.Share -> setPublic(dialog.video, isPublic = true)
            }
        }

        fun onMessageShown() = _uiState.update { it.copy(message = null) }

        private fun remove(video: WatchedVideo) =
            save(video) {
                val result = videoRepository.removeMyVideo(video.id)
                // Already gone, removed on another device: what the learner asked for.
                val isGone =
                    result is AppResult.Success ||
                        (result as? AppResult.Failure)?.error.isNotFound()
                _uiState.update { state ->
                    if (isGone) {
                        state.copy(
                            mine = state.mine.filterNot { it.id == video.id },
                            message = MyVideosMessage.Removed,
                        )
                    } else {
                        state.copy(message = MyVideosMessage.RemoveFailed)
                    }
                }
            }

        private fun setPublic(
            video: WatchedVideo,
            isPublic: Boolean,
        ) = save(video) {
            _uiState.update { it.withPublic(video.id, isPublic) }
            val name = user?.fullName.orEmpty()
            when (val result = videoRepository.setVideoPublic(video.id, isPublic, name)) {
                is AppResult.Success ->
                    _uiState.update {
                        val duplicate = result.data
                        it.copy(
                            message =
                                when {
                                    !isPublic -> MyVideosMessage.ShareStopped
                                    duplicate != null -> MyVideosMessage.AlreadyShared(duplicate)
                                    else -> MyVideosMessage.Shared
                                },
                        )
                    }
                is AppResult.Failure ->
                    _uiState.update {
                        it
                            .withPublic(video.id, !isPublic)
                            .copy(message = MyVideosMessage.ShareFailed)
                    }
            }
        }

        private fun save(
            video: WatchedVideo,
            change: suspend () -> Unit,
        ) {
            if (video.id in _uiState.value.saving) return
            // A reload already under way would answer with the list from before this change.
            val isReloading = loadJob?.isActive == true
            loadJob?.cancel()
            _uiState.update { it.copy(saving = it.saving + video.id) }
            viewModelScope.launch {
                change()
                _uiState.update { it.copy(saving = it.saving - video.id) }
                if (isReloading && _uiState.value.saving.isEmpty()) load()
            }
        }

        private fun MyVideosUiState.withPublic(
            id: String,
            isPublic: Boolean,
        ) = copy(mine = mine.map { if (it.id == id) it.copy(isPublic = isPublic) else it })

        private fun AppError?.isNotFound(): Boolean =
            (this as? AppError.Server)?.code == CODE_WATCHED_VIDEO_NOT_FOUND

        private fun load() {
            loadJob?.cancel()
            freshProgress.clear()
            loadJob =
                viewModelScope.launch {
                    coroutineScope {
                        val progress = async { videoRepository.getWatchProgress() }
                        showVideos()
                        showProgress(progress.await())
                    }
                }
        }

        private suspend fun showVideos() {
            when (val result = videoRepository.getMyVideos()) {
                is AppResult.Success ->
                    _uiState.update { state ->
                        val opened = openedLink?.takeIf { it == state.link }?.let(::youTubeVideoId)
                        val isAdded = result.data.mine.any { it.videoId == opened }
                        state.copy(
                            mine = result.data.mine,
                            shared = result.data.shared,
                            link = if (isAdded) "" else state.link,
                            isLoading = false,
                            isRefreshing = false,
                            error = null,
                            refreshError = null,
                        )
                    }
                is AppResult.Failure ->
                    _uiState.update { state ->
                        val failed = state.copy(isLoading = false, isRefreshing = false)
                        if (state.isLoading) {
                            failed.copy(error = result.error)
                        } else {
                            failed.copy(refreshError = result.error)
                        }
                    }
            }
        }

        private fun showProgress(result: AppResult<List<WatchProgress>>) =
            _uiState.update {
                when (result) {
                    is AppResult.Success ->
                        it.copy(
                            progress =
                                result.data.associateBy { saved -> saved.videoId } + freshProgress,
                            isProgressMissing = false,
                        )
                    is AppResult.Failure -> it.copy(isProgressMissing = it.progress.isEmpty())
                }
            }
    }

package com.toeicspace.android.feature.video.presentation.path

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.video.domain.LearningPath
import com.toeicspace.android.feature.video.domain.VideoRepository
import com.toeicspace.android.feature.video.domain.VideoTrack
import com.toeicspace.android.feature.video.domain.WatchProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LearningPathUiState(
    val track: VideoTrack = VideoTrack.EASY,
    /** The path of [track], null until it is loaded. */
    val path: LearningPath? = null,
    /** From any track loaded so far, so the chips keep their numbers while another one loads. */
    val trackCounts: Map<VideoTrack, Int> = emptyMap(),
    val isLoading: Boolean = true,
    val error: AppError? = null,
    /** By YouTube id; empty for guests. Null while a learner's progress is not known. */
    val progress: Map<String, WatchProgress>? = null,
    val isProgressMissing: Boolean = false,
) {
    /** The first step not finished yet; null when all are, or when the progress is not known. */
    val nextIndex: Int?
        get() {
            val known = progress ?: return null
            return path
                ?.steps
                ?.indexOfFirst { known[it.video.videoId]?.completed != true }
                ?.takeIf { it >= 0 }
        }

    val watchedCount: Int
        get() = path?.steps.orEmpty().count { progress?.get(it.video.videoId)?.completed == true }
}

/** "Lộ trình nghe": public, with the learner's progress and last chosen track when signed in. */
@HiltViewModel
class LearningPathViewModel
    @Inject
    constructor(
        private val videoRepository: VideoRepository,
        sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(LearningPathUiState())
        val uiState: StateFlow<LearningPathUiState> = _uiState.asStateFlow()

        private val loaded = mutableMapOf<VideoTrack, LearningPath>()
        private var isSignedIn = false
        private var pathJob: Job? = null

        init {
            viewModelScope.launch {
                sessionRepository.session
                    .filterIsInstance<SessionState.Ready>()
                    .distinctUntilChangedBy { it.user?.id }
                    .collect { session ->
                        isSignedIn = session.isSignedIn
                        _uiState.update {
                            it.copy(
                                progress = if (isSignedIn) null else emptyMap(),
                                isProgressMissing = false,
                            )
                        }
                        if (isSignedIn) loadProgress()
                        loadFirstPath()
                    }
            }
            viewModelScope.launch {
                videoRepository.savedProgress.collect { saved ->
                    // While the rest is unknown, one entry would make the other steps look unwatched.
                    _uiState.update {
                        it.copy(progress = it.progress?.plus(saved.videoId to saved))
                    }
                }
            }
        }

        fun onTrackSelect(track: VideoTrack) {
            if (track == _uiState.value.track) return
            loadPath(track)
            // Only a convenience for next time: the chosen track is on screen either way.
            if (isSignedIn) viewModelScope.launch { videoRepository.savePathTrack(track) }
        }

        fun onRetry() = loadPath(_uiState.value.track)

        fun onRetryProgress() {
            _uiState.update { it.copy(isProgressMissing = false) }
            loadProgress()
        }

        /** Opens on the track the learner chose last; a tap on another one meanwhile wins. */
        private fun loadFirstPath() {
            if (!isSignedIn) return loadPath(_uiState.value.track)
            pathJob?.cancel()
            pathJob =
                viewModelScope.launch {
                    val saved = (videoRepository.getPathTrack() as? AppResult.Success)?.data
                    fetchPath(saved ?: _uiState.value.track)
                }
        }

        private fun loadPath(track: VideoTrack) {
            pathJob?.cancel()
            pathJob = viewModelScope.launch { fetchPath(track) }
        }

        private suspend fun fetchPath(track: VideoTrack) {
            val known = loaded[track]
            _uiState.update {
                it.copy(track = track, path = known, isLoading = known == null, error = null)
            }
            if (known != null) return
            when (val result = videoRepository.getLearningPath(track)) {
                is AppResult.Success -> {
                    loaded[track] = result.data
                    _uiState.update {
                        it.copy(
                            path = result.data,
                            trackCounts = result.data.trackCounts,
                            isLoading = false,
                        )
                    }
                }
                is AppResult.Failure ->
                    _uiState.update { it.copy(isLoading = false, error = result.error) }
            }
        }

        private fun loadProgress() {
            viewModelScope.launch {
                val result = videoRepository.getWatchProgress()
                if (!isSignedIn) return@launch
                _uiState.update {
                    when (result) {
                        is AppResult.Success ->
                            it.copy(progress = result.data.associateBy { saved -> saved.videoId })
                        is AppResult.Failure -> it.copy(isProgressMissing = true)
                    }
                }
            }
        }
    }

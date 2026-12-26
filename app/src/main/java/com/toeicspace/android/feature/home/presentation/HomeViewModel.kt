package com.toeicspace.android.feature.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.classes.domain.StudentClass
import com.toeicspace.android.feature.classes.domain.StudentClassRepository
import com.toeicspace.android.feature.classes.domain.StudentClassStatus
import com.toeicspace.android.feature.dictation.domain.DictationRepository
import com.toeicspace.android.feature.dictation.domain.DictationRoadmap
import com.toeicspace.android.feature.enrollment.domain.EnrollmentRepository
import com.toeicspace.android.feature.enrollment.domain.MyCourse
import com.toeicspace.android.feature.vocabulary.domain.ReviewRepository
import com.toeicspace.android.feature.vocabulary.domain.ReviewSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The dictation stage to carry on with, shown once the learner has started the roadmap. */
data class HomeDictation(
    val level: Int,
    val stage: Int,
    val courseId: Int,
    val title: String,
    val passed: Int,
    val total: Int,
)

/**
 * The "Hôm nay" page of a signed-in learner. Each row comes from its own repository and is left
 * out (null or empty) when it fails or has nothing to show, so one broken service never blanks
 * the page.
 */
data class HomeUiState(
    /** True until the first load has finished. */
    val isLoading: Boolean = true,
    val course: MyCourse? = null,
    val review: ReviewSummary? = null,
    /** Classes not completed or archived; the paused ones come last. */
    val classes: List<StudentClass> = emptyList(),
    val dictation: HomeDictation? = null,
) {
    /** Words are due, or some were reviewed today (the row then shows as done). */
    val showReview: Boolean
        get() = review != null && (review.due > 0 || review.reviewedToday > 0)

    /**
     * Today's review is ticked off once nothing is due or the daily goal is met with no quiz left
     * half-way. Due can stay above zero after a full session: a deck holds more words than one
     * session, and the words answered wrong come back the same day.
     */
    val reviewDone: Boolean
        get() =
            review != null &&
                review.activeReview == null &&
                (review.due == 0 || review.reviewedToday >= review.dailyGoal)

    /** Rows still to do today, for the chip in the page header. */
    val openTasks: Int
        get() =
            listOfNotNull(
                course,
                review?.takeUnless { reviewDone },
                // A paused class has nothing to do until it resumes.
                classes.firstOrNull()?.takeUnless { it.status == StudentClassStatus.PAUSED },
                dictation,
            ).size

    val isEmpty: Boolean
        get() =
            !isLoading &&
                course == null &&
                !showReview &&
                classes.isEmpty() &&
                dictation == null
}

@HiltViewModel
class HomeViewModel
    @Inject
    constructor(
        private val enrollmentRepository: EnrollmentRepository,
        private val reviewRepository: ReviewRepository,
        private val classRepository: StudentClassRepository,
        private val dictationRepository: DictationRepository,
        sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(HomeUiState())
        val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

        private var signedIn = false
        private var loadJob: Job? = null

        init {
            viewModelScope.launch {
                sessionRepository.session
                    .filterIsInstance<SessionState.Ready>()
                    .map { it.isSignedIn }
                    .distinctUntilChanged()
                    .collect { isSignedIn ->
                        signedIn = isSignedIn
                        _uiState.value = HomeUiState(isLoading = isSignedIn)
                        if (isSignedIn) load()
                    }
            }
        }

        /** Back on the tab (after a lesson, a review or a dictation stage): the rows may have moved on. */
        fun onRefresh() {
            if (signedIn && loadJob?.isActive != true) load()
        }

        private fun load() {
            loadJob?.cancel()
            loadJob =
                viewModelScope.launch {
                    val course =
                        async {
                            enrollmentRepository.getMyCourses(
                                search = "",
                                page = 1,
                                pageSize = 1,
                            )
                        }
                    val review = async { reviewRepository.getSummary() }
                    val classes = async { classRepository.getMyClasses() }
                    val roadmap = async { dictationRepository.getRoadmap() }
                    _uiState.value =
                        HomeUiState(
                            isLoading = false,
                            course =
                                (course.await() as? AppResult.Success)
                                    ?.data
                                    ?.items
                                    ?.firstOrNull(),
                            review = (review.await() as? AppResult.Success)?.data?.data,
                            classes =
                                (classes.await() as? AppResult.Success)
                                    ?.data
                                    ?.filterNot { it.isReadOnly }
                                    ?.sortedBy { it.status == StudentClassStatus.PAUSED }
                                    .orEmpty(),
                            dictation =
                                (roadmap.await() as? AppResult.Success)
                                    ?.data
                                    ?.toHomeDictation(),
                        )
                }
        }
    }

/** Only a learner who has passed a sentence gets a "continue" row; the rest see the practice tab. */
private fun DictationRoadmap.toHomeDictation(): HomeDictation? {
    if (!authenticated || passedCount == 0) return null
    val (level, stage) = continueStage ?: return null
    return HomeDictation(
        level = level.level,
        stage = stage.number,
        courseId = stage.courseId,
        title = stage.title,
        passed = stage.passedCount,
        total = stage.itemCount,
    )
}

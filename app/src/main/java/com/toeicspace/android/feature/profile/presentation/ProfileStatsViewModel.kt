package com.toeicspace.android.feature.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.dictation.domain.DictationRepository
import com.toeicspace.android.feature.vocabulary.domain.ReviewRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What the learner has collected so far; a number that could not be read is null. */
data class ProfileStats(
    val reviewStreak: Int? = null,
    val stagesPassed: Int? = null,
    val wordsLearned: Int? = null,
)

/** The three numbers on the profile card of a member. */
@HiltViewModel
class ProfileStatsViewModel
    @Inject
    constructor(
        private val reviewRepository: ReviewRepository,
        private val dictationRepository: DictationRepository,
    ) : ViewModel() {
        private val _stats = MutableStateFlow(ProfileStats())
        val stats: StateFlow<ProfileStats> = _stats.asStateFlow()

        private var loadJob: Job? = null

        /** Every time the tab opens: a round played elsewhere may have moved the numbers. */
        fun onResume() {
            if (loadJob?.isActive == true) return
            loadJob =
                viewModelScope.launch {
                    val review = async { reviewRepository.getSummary() }
                    val roadmap = async { dictationRepository.getRoadmap() }
                    val summary = (review.await() as? AppResult.Success)?.data?.data
                    val levels = (roadmap.await() as? AppResult.Success)?.data?.levels
                    _stats.value =
                        ProfileStats(
                            reviewStreak = summary?.streakDays,
                            stagesPassed = levels?.sumOf { it.stagesCompleted },
                            wordsLearned = summary?.learned,
                        )
                }
        }
    }

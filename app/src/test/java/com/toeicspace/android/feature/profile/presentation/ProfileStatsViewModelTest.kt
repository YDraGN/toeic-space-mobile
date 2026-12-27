package com.toeicspace.android.feature.profile.presentation

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.testing.FakeDictationRepository
import com.toeicspace.android.testing.FakeReviewRepository
import com.toeicspace.android.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class ProfileStatsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val review = FakeReviewRepository()
    private val dictation = FakeDictationRepository()

    @Test
    fun `a source that fails only leaves out its own number`() {
        dictation.roadmap = AppResult.Failure(AppError.Network)
        val viewModel = ProfileStatsViewModel(review, dictation)
        assertEquals(ProfileStats(), viewModel.stats.value)

        viewModel.onResume()

        val summary = (review.summary as AppResult.Success).data.data
        assertEquals(summary.streakDays, viewModel.stats.value.reviewStreak)
        assertEquals(summary.learned, viewModel.stats.value.wordsLearned)
        assertNull(viewModel.stats.value.stagesPassed)
    }
}

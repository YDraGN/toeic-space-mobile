package com.toeicspace.android.feature.vocabulary.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navOptions
import com.toeicspace.android.feature.vocabulary.domain.ReviewSource
import com.toeicspace.android.feature.vocabulary.presentation.review.ReviewSessionRoute
import kotlinx.serialization.Serializable

/**
 * Full-screen review session above the shell. [source] is a [ReviewSource] name; [folderId] goes with
 * FOLDER.
 */
@Serializable
data class ReviewSessionDestination(
    val source: String,
    val folderId: String? = null,
) {
    companion object {
        const val ARG_SOURCE = "source"
        const val ARG_FOLDER_ID = "folderId"
    }
}

fun NavController.navigateToReviewSession(
    source: ReviewSource,
    folderId: String? = null,
) = navigate(ReviewSessionDestination(source.name, folderId), navOptions { launchSingleTop = true })

fun NavGraphBuilder.reviewSessionScreen(
    onBack: () -> Unit,
    onBackToVocabulary: () -> Unit,
) {
    composable<ReviewSessionDestination> {
        ReviewSessionRoute(onBackClick = onBack, onBackToVocabulary = onBackToVocabulary)
    }
}

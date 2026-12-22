package com.toeicspace.android.feature.vocabulary.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navOptions
import com.toeicspace.android.feature.vocabulary.domain.ReviewSource
import com.toeicspace.android.feature.vocabulary.presentation.library.AddWordRoute
import com.toeicspace.android.feature.vocabulary.presentation.library.LibraryRoute
import kotlinx.serialization.Serializable

/** "Sổ từ của tôi": the learner's saved words. */
@Serializable
data object LibraryDestination

/** The form for a new word, saved into [folderId] unless the learner picks another folder. */
@Serializable
data class AddWordDestination(
    val folderId: String? = null,
) {
    companion object {
        const val ARG_FOLDER_ID = "folderId"
    }
}

private val SingleTop = navOptions { launchSingleTop = true }

fun NavController.navigateToLibrary() = navigate(LibraryDestination, SingleTop)

fun NavController.navigateToAddWord(folderId: String?) =
    navigate(AddWordDestination(folderId), SingleTop)

fun NavGraphBuilder.libraryScreens(
    onBack: () -> Unit,
    onAddWord: (folderId: String?) -> Unit,
    onStartReview: (source: ReviewSource, folderId: String?) -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
) {
    composable<LibraryDestination> {
        LibraryRoute(
            onBackClick = onBack,
            onAddWordClick = onAddWord,
            onStartReview = onStartReview,
            onSignInClick = onSignInClick,
            onSignUpClick = onSignUpClick,
        )
    }
    composable<AddWordDestination> { AddWordRoute(onBackClick = onBack) }
}

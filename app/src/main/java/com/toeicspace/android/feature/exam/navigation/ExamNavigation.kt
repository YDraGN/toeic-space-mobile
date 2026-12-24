package com.toeicspace.android.feature.exam.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navOptions
import androidx.navigation.toRoute
import com.toeicspace.android.feature.exam.presentation.detail.PracticeSetRoute
import com.toeicspace.android.feature.exam.presentation.detail.TestDetailRoute
import com.toeicspace.android.feature.exam.presentation.home.ExamHomeRoute
import com.toeicspace.android.feature.exam.presentation.player.ExamPlayerRoute
import com.toeicspace.android.feature.exam.presentation.result.ExamResultRoute
import kotlinx.serialization.Serializable

/**
 * Full-screen practice home, for an entry point outside the Practice tab (e.g. a card of the
 * practice hub).
 */
@Serializable
data object ExamHomeDestination

/** Overview of one full test: start a mock test, practise chosen parts or continue. */
@Serializable
data class ExamTestDestination(
    val testId: String,
) {
    companion object {
        const val ARG_TEST_ID = "testId"
    }
}

/** One part practice set: pick a selection and start or continue. */
@Serializable
data class ExamSetDestination(
    val setId: String,
) {
    companion object {
        const val ARG_SET_ID = "setId"
    }
}

/** The exam paper of an attempt; [review] = the read-only answers of a completed attempt. */
@Serializable
data class ExamPlayerDestination(
    val attemptId: String,
    val review: Boolean = false,
    /** Given by a class: taking it again starts from the assignment, not from the result. */
    val forAssignment: Boolean = false,
) {
    companion object {
        const val ARG_ATTEMPT_ID = "attemptId"
        const val ARG_REVIEW = "review"
    }
}

@Serializable
data class ExamResultDestination(
    val attemptId: String,
    val forAssignment: Boolean = false,
) {
    companion object {
        const val ARG_ATTEMPT_ID = "attemptId"
        const val ARG_FOR_ASSIGNMENT = "forAssignment"
    }
}

private val SingleTop = navOptions { launchSingleTop = true }

fun NavController.navigateToExamHome() = navigate(ExamHomeDestination, SingleTop)

fun NavController.navigateToExamTest(testId: String) =
    navigate(ExamTestDestination(testId), SingleTop)

fun NavController.navigateToExamSet(setId: String) = navigate(ExamSetDestination(setId), SingleTop)

fun NavController.navigateToExamPlayer(
    attemptId: String,
    forAssignment: Boolean = false,
) = navigate(ExamPlayerDestination(attemptId, forAssignment = forAssignment), SingleTop)

fun NavController.navigateToExamReview(attemptId: String) =
    navigate(ExamPlayerDestination(attemptId, review = true), SingleTop)

fun NavController.navigateToExamResult(attemptId: String) =
    navigate(ExamResultDestination(attemptId), SingleTop)

/** Submitted: the result replaces the exam paper, so Back does not reopen a finished attempt. */
fun NavController.replaceExamPlayerWithResult(
    attemptId: String,
    forAssignment: Boolean = false,
) = navigate(ExamResultDestination(attemptId, forAssignment)) {
    popUpTo<ExamPlayerDestination> { inclusive = true }
    launchSingleTop = true
}

/** A retake from the result page replaces the result with the new attempt's paper. */
fun NavController.replaceExamResultWithPlayer(attemptId: String) =
    navigate(ExamPlayerDestination(attemptId)) {
        popUpTo<ExamResultDestination> { inclusive = true }
        launchSingleTop = true
    }

/** Every exam screen above the shell. Wire them once in the root graph. */
fun NavGraphBuilder.examScreens(
    navController: NavController,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
) {
    val onBack: () -> Unit = { navController.popBackStack() }
    composable<ExamHomeDestination> {
        ExamHomeRoute(
            onBackClick = onBack,
            onTestClick = navController::navigateToExamTest,
            onSetClick = navController::navigateToExamSet,
            onAttemptClick = { id, completed ->
                if (completed) {
                    navController.navigateToExamResult(
                        id,
                    )
                } else {
                    navController.navigateToExamPlayer(id)
                }
            },
            onSignInClick = onSignInClick,
            onSignUpClick = onSignUpClick,
        )
    }
    composable<ExamTestDestination> {
        TestDetailRoute(
            onBackClick = onBack,
            onOpenAttempt = { navController.navigateToExamPlayer(it) },
            onSignInClick = onSignInClick,
            onSignUpClick = onSignUpClick,
        )
    }
    composable<ExamSetDestination> {
        PracticeSetRoute(
            onBackClick = onBack,
            onOpenAttempt = { navController.navigateToExamPlayer(it) },
            onSignInClick = onSignInClick,
            onSignUpClick = onSignUpClick,
        )
    }
    composable<ExamPlayerDestination> { entry ->
        val forAssignment = entry.toRoute<ExamPlayerDestination>().forAssignment
        ExamPlayerRoute(
            onBackClick = onBack,
            onFinished = { navController.replaceExamPlayerWithResult(it, forAssignment) },
            onSignInClick = onSignInClick,
        )
    }
    composable<ExamResultDestination> {
        ExamResultRoute(
            onBackClick = onBack,
            onReviewClick = navController::navigateToExamReview,
            onOpenAttempt = navController::replaceExamResultWithPlayer,
        )
    }
}

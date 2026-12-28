package com.toeicspace.android.feature.dictation.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navOptions
import androidx.navigation.toRoute
import com.toeicspace.android.feature.dictation.domain.DictationMode
import com.toeicspace.android.feature.dictation.presentation.play.DictationPlayRoute
import com.toeicspace.android.feature.dictation.presentation.roadmap.DictationRoadmapRoute
import kotlinx.serialization.Serializable

/** The TOEIC roadmap (web `/games/dictation?pack=`), above the shell in the root graph. */
@Serializable
data object DictationRoadmapDestination

/** One stage of the roadmap (web `/games/dictation/toeic?level=&stage=&course=&mode=`). */
@Serializable
data class DictationPlayDestination(
    val level: Int,
    val stage: Int,
    val courseId: Int,
    /** A [DictationMode] name. */
    val mode: String = DictationMode.BASIC.name,
) {
    companion object {
        const val ARG_LEVEL = "level"
        const val ARG_STAGE = "stage"
        const val ARG_COURSE_ID = "courseId"
        const val ARG_MODE = "mode"
    }
}

private val SingleTop = navOptions { launchSingleTop = true }

fun NavController.navigateToDictation() = navigate(DictationRoadmapDestination, SingleTop)

fun NavController.navigateToDictationStage(
    level: Int,
    stage: Int,
    courseId: Int,
    mode: DictationMode = DictationMode.BASIC,
) = navigate(DictationPlayDestination(level, stage, courseId, mode.name), SingleTop)

/**
 * After signing in: the stage the guest left, opened anew so that it counts for the account.
 * False when no stage was open.
 */
fun NavController.returnToDictationStageAfterSignIn(): Boolean {
    val stage =
        try {
            getBackStackEntry<DictationPlayDestination>().toRoute<DictationPlayDestination>()
        } catch (_: IllegalArgumentException) {
            return false
        }
    navigate(stage) { popUpTo<DictationPlayDestination> { inclusive = true } }
    return true
}

fun NavGraphBuilder.dictationScreens(
    onBack: () -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
    onPlayStage: (level: Int, stage: Int, courseId: Int, mode: DictationMode) -> Unit,
) {
    composable<DictationRoadmapDestination> {
        DictationRoadmapRoute(
            onBackClick = onBack,
            onSignInClick = onSignInClick,
            onPlayStage = onPlayStage,
        )
    }
    composable<DictationPlayDestination> {
        DictationPlayRoute(
            onBackClick = onBack,
            onSignInClick = onSignInClick,
            onSignUpClick = onSignUpClick,
        )
    }
}

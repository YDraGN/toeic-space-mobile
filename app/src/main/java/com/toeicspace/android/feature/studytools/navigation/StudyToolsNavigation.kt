package com.toeicspace.android.feature.studytools.navigation

import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navOptions
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.presentation.reminder.ReminderRoute
import com.toeicspace.android.feature.studytools.presentation.timer.TimerRoute
import kotlinx.serialization.Serializable

/** "Lịch nhắc học". */
@Serializable
data object ReminderDestination

/** "Bộ đếm giờ". */
@Serializable
data object TimerDestination

/** Where the key in the header of the tabs leads. */
data class StudyToolsEntry(
    val onRemindersClick: () -> Unit,
    val onTimerClick: () -> Unit,
)

fun NavController.navigateToReminders() =
    navigateToTool(ReminderDestination, from = TimerDestination)

fun NavController.navigateToTimer() = navigateToTool(TimerDestination, from = ReminderDestination)

/** The two pages link to each other, so going back and forth must not pile them up. */
private fun NavController.navigateToTool(
    destination: Any,
    from: Any,
) {
    val isUnderneath = previousBackStackEntry?.destination?.hasRoute(destination::class) == true
    if (isUnderneath && currentDestination?.hasRoute(from::class) == true) {
        popBackStack()
    } else {
        navigate(destination, navOptions { launchSingleTop = true })
    }
}

fun NavController.studyToolsEntry() =
    StudyToolsEntry(
        onRemindersClick = { navigateToReminders() },
        onTimerClick = { navigateToTimer() },
    )

fun NavGraphBuilder.studyToolsScreens(
    navController: NavController,
    onOpenContent: (StudyContent) -> Unit,
    onSignUpClick: () -> Unit,
    onSignInClick: () -> Unit,
) {
    composable<ReminderDestination> {
        ReminderRoute(
            onBack = { navController.popBackStack() },
            onOpenTimer = { navController.navigateToTimer() },
            onSignUpClick = onSignUpClick,
            onSignInClick = onSignInClick,
        )
    }
    composable<TimerDestination> {
        TimerRoute(
            onBack = { navController.popBackStack() },
            onOpenReminders = { navController.navigateToReminders() },
            onOpenContent = onOpenContent,
            onSignInClick = onSignInClick,
        )
    }
}

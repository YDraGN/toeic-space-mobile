package com.toeicspace.android.feature.profile.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navOptions
import com.toeicspace.android.feature.profile.presentation.AccountInfoRoute
import com.toeicspace.android.feature.profile.presentation.teacher.TeacherApplicationRoute
import kotlinx.serialization.Serializable

/** Full-screen account details above the shell in the root graph, so the tabs are hidden. */
@Serializable
data object AccountInfoDestination

/** Applying to become a teacher and following the application. */
@Serializable
data object TeacherApplicationDestination

/** Tapping twice opens one copy, not a stack of them. */
private val SingleTop = navOptions { launchSingleTop = true }

fun NavController.navigateToAccountInfo() = navigate(AccountInfoDestination, SingleTop)

fun NavController.navigateToTeacherApplication() =
    navigate(TeacherApplicationDestination, SingleTop)

fun NavGraphBuilder.accountInfoScreen(onBack: () -> Unit) {
    composable<AccountInfoDestination> { AccountInfoRoute(onBackClick = onBack) }
}

/** [onSessionEnded] also follows the sign-out offered once the account's role has changed. */
fun NavGraphBuilder.teacherApplicationScreen(
    onBack: () -> Unit,
    onSessionEnded: () -> Unit,
) {
    composable<TeacherApplicationDestination> {
        TeacherApplicationRoute(onBackClick = onBack, onSessionEnded = onSessionEnded)
    }
}

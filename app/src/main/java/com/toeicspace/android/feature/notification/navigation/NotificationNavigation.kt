package com.toeicspace.android.feature.notification.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navOptions
import com.toeicspace.android.feature.notification.domain.NotificationTarget
import com.toeicspace.android.feature.notification.presentation.NotificationsRoute
import kotlinx.serialization.Serializable

@Serializable
data object NotificationsDestination

fun NavController.navigateToNotifications() =
    navigate(NotificationsDestination, navOptions { launchSingleTop = true })

fun NavGraphBuilder.notificationsScreen(
    onBack: () -> Unit,
    onOpenTarget: (NotificationTarget) -> Unit,
) {
    composable<NotificationsDestination> {
        NotificationsRoute(onBackClick = onBack, onOpenTarget = onOpenTarget)
    }
}

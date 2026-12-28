package com.toeicspace.android.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.toeicspace.android.feature.notification.navigation.navigateToNotifications
import com.toeicspace.android.feature.notification.presentation.NotificationTapViewModel
import com.toeicspace.android.feature.splash.navigation.SplashDestination

/**
 * Opens what a tapped push notification is about, once the splash screen is gone. The notification
 * list goes underneath: Back leads there, and the page opens anew even when the same kind of page
 * (another class, say) was on top, which single top would otherwise reuse.
 */
@Composable
internal fun OpenTappedNotification(
    navController: NavHostController,
    viewModel: NotificationTapViewModel,
) {
    val pending by viewModel.pending.collectAsStateWithLifecycle()
    val entry by navController.currentBackStackEntryAsState()
    val isPastSplash = entry?.destination?.hasRoute<SplashDestination>() == false
    LaunchedEffect(pending, isPastSplash) {
        val tap = pending
        if (tap == null || !isPastSplash) return@LaunchedEffect
        viewModel.onOpened()
        navController.navigateToNotifications()
        tap.target?.let(navController::openNotificationTarget)
    }
}

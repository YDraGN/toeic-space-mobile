package com.toeicspace.android

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.core.graphics.drawable.toDrawable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.toeicspace.android.core.analytics.AnalyticsHelper
import com.toeicspace.android.core.analytics.ProvideMonitoring
import com.toeicspace.android.core.analytics.TrackScreenViews
import com.toeicspace.android.core.crash.CrashReporter
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.data.repository.ThemeRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.core.model.ThemePreference
import com.toeicspace.android.core.network.NetworkMonitor
import com.toeicspace.android.core.ui.components.LocalNetworkMonitor
import com.toeicspace.android.core.ui.theme.DarkToeicColors
import com.toeicspace.android.core.ui.theme.LightToeicColors
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.notification.navigation.navigateToNotifications
import com.toeicspace.android.feature.notification.presentation.InAppNoticeHost
import com.toeicspace.android.feature.notification.presentation.NotificationTapViewModel
import com.toeicspace.android.feature.studytools.presentation.open.StudyOpenViewModel
import com.toeicspace.android.ui.OpenTappedNotification
import com.toeicspace.android.ui.StudyToolsHost
import com.toeicspace.android.ui.ToeicSpaceNavHost
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var analytics: AnalyticsHelper

    @Inject lateinit var crashReporter: CrashReporter

    @Inject lateinit var networkMonitor: NetworkMonitor

    @Inject lateinit var themeRepository: ThemeRepository

    @Inject lateinit var sessionRepository: SessionRepository

    private val notificationTapViewModel: NotificationTapViewModel by viewModels()

    private val studyOpenViewModel: StudyOpenViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A recreated activity still has the intent it was first opened with.
        if (savedInstanceState == null) readNotificationTap(intent)
        enableEdgeToEdge()
        setContent {
            // Nothing is drawn until the choice is read, so the app never flashes the wrong theme.
            val theme = themeRepository.theme.collectAsStateWithLifecycle(initialValue = null).value
            val isDark = theme?.isDark(isSystemInDarkTheme()) ?: return@setContent
            LaunchedEffect(isDark) { applySystemBars(isDark) }
            ToeicSpaceTheme(darkTheme = isDark) {
                ProvideMonitoring(analytics = analytics, crashReporter = crashReporter) {
                    val navController = rememberNavController()
                    TrackScreenViews(navController)
                    // Exposes Modifier.testTag as the view resource id, so Maestro can find fields by id.
                    Box(modifier = Modifier.semantics { testTagsAsResourceId = true }) {
                        CompositionLocalProvider(LocalNetworkMonitor provides networkMonitor) {
                            ToeicSpaceNavHost(
                                navController = navController,
                                onOpenStudyContent = studyOpenViewModel::open,
                            )
                        }
                        OpenTappedNotification(navController, notificationTapViewModel)
                        StudyToolsHost(navController, studyOpenViewModel)
                        val session by sessionRepository.session.collectAsStateWithLifecycle(null)
                        val isSignedIn = (session as? SessionState.Ready)?.isSignedIn == true
                        InAppNoticeHost(
                            onOpenList =
                                { navController.navigateToNotifications() }.takeIf { isSignedIn },
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readNotificationTap(intent)
    }

    private fun readNotificationTap(intent: Intent) {
        // Reopened from Recents: the same intent again, not a new tap.
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        notificationTapViewModel.onTapped(intent::getStringExtra)
        studyOpenViewModel.onTapped(intent::getStringExtra)
    }

    /** Bar icons and the window behind the page follow the app's theme, not the device's. */
    private fun applySystemBars(isDark: Boolean) {
        val style =
            if (isDark) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        val colors = if (isDark) DarkToeicColors else LightToeicColors
        window.setBackgroundDrawable(colors.page.toArgb().toDrawable())
    }
}

private fun ThemePreference.isDark(isDeviceDark: Boolean): Boolean =
    when (this) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> isDeviceDark
    }

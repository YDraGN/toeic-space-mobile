package com.toeicspace.android

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.LaunchedEffect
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
import com.toeicspace.android.core.data.repository.ThemeRepository
import com.toeicspace.android.core.model.ThemePreference
import com.toeicspace.android.core.ui.theme.DarkToeicColors
import com.toeicspace.android.core.ui.theme.LightToeicColors
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.ui.ToeicSpaceNavHost
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var analytics: AnalyticsHelper

    @Inject lateinit var crashReporter: CrashReporter

    @Inject lateinit var themeRepository: ThemeRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                        ToeicSpaceNavHost(navController = navController)
                    }
                }
            }
        }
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

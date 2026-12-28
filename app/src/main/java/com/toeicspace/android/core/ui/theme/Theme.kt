package com.toeicspace.android.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember

/**
 * The app theme. Light by default: the app follows the learner's choice in
 * [com.toeicspace.android.core.model.ThemePreference], not the device, until every screen has a
 * finished dark version.
 */
@Composable
fun ToeicSpaceTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkToeicColors else LightToeicColors
    val colorScheme = remember(colors) { colors.toColorScheme() }
    CompositionLocalProvider(LocalToeicColors provides colors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ToeicSpaceTypography,
            shapes = ToeicSpaceShapes,
            content = content,
        )
    }
}

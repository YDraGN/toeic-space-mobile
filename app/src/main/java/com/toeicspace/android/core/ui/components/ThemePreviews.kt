package com.toeicspace.android.core.ui.components

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme

/**
 * The four looks every shared component and screen has to survive: light, dark, the narrowest
 * phone, and text at 200%. Wrap the content in [PreviewTheme] so the dark one is really dark.
 */
@Preview(name = "Light", widthDp = 390)
@Preview(name = "Dark", widthDp = 390, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Narrow 320dp", widthDp = 320)
@Preview(name = "Font 200%", widthDp = 390, fontScale = 2f)
internal annotation class ThemePreviews

/** [ThemePreviews] for a whole screen, at phone height. */
@Preview(name = "Light", widthDp = 390, heightDp = 844)
@Preview(name = "Dark", widthDp = 390, heightDp = 844, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Narrow 320dp", widthDp = 320, heightDp = 640)
@Preview(name = "Font 200%", widthDp = 390, heightDp = 844, fontScale = 2f)
internal annotation class ScreenPreviews

/** The app theme on the page background; follows the preview's own light or dark mode. */
@Composable
internal fun PreviewTheme(content: @Composable () -> Unit) {
    ToeicSpaceTheme(darkTheme = isSystemInDarkTheme()) {
        Box(modifier = Modifier.pageBackground()) { content() }
    }
}

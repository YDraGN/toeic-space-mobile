package com.toeicspace.android.core.ui

import android.content.ActivityNotFoundException
import android.content.Context
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.net.toUri

/**
 * Pages of the web app shown inside this one. `from=app` asks the web for the version without its
 * own header, footer and links that leave the page.
 */
object WebPages {
    private const val BASE_URL = "https://toeicspace.dpdns.org"

    const val TERMS = "$BASE_URL/terms?from=app"
    const val PRIVACY = "$BASE_URL/privacy?from=app"
}

private const val DARK_LUMINANCE = 0.5f

/**
 * Opens [url] in a browser tab on top of the app, so closing it returns to the same screen.
 * [toolbarColor] tints the bar above the page. False when no browser can show the link.
 */
fun Context.openInCustomTab(
    url: String,
    toolbarColor: Color? = null,
): Boolean {
    val builder = CustomTabsIntent.Builder().setShowTitle(true)
    if (toolbarColor != null) {
        // The app has its own light and dark setting, which the browser would not know about.
        val colorScheme =
            if (toolbarColor.luminance() < DARK_LUMINANCE) {
                CustomTabsIntent.COLOR_SCHEME_DARK
            } else {
                CustomTabsIntent.COLOR_SCHEME_LIGHT
            }
        builder
            .setColorScheme(colorScheme)
            .setDefaultColorSchemeParams(
                CustomTabColorSchemeParams.Builder().setToolbarColor(toolbarColor.toArgb()).build(),
            )
    }
    return try {
        builder.build().launchUrl(this, url.toUri())
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

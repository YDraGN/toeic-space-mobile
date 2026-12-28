package com.toeicspace.android.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Tinted tones for tags, badges and section icons: a fill with a text color of the same hue
 * (WCAG AA on the fill). Badges always carry one of these, never plain grey.
 */
@Immutable
data class TagTone(
    val container: Color,
    val content: Color,
)

/**
 * The app's palette for one theme. Cards are drawn like game pieces: a [line] outline on [card],
 * with a hard [shadow] beside it. Read it through the names in `Color.kt`, or through
 * [LocalToeicColors] in drawing code.
 */
@Immutable
data class ToeicColors(
    val isDark: Boolean,
    /** Main and secondary text. */
    val ink: Color,
    val inkSoft: Color,
    /** Page background, the squared-paper lines on it, and the card on top. */
    val page: Color,
    val grid: Color,
    val card: Color,
    /** Outline of cards, buttons and fields; the hard shadow of a card; the lip under a button. */
    val line: Color,
    val shadow: Color,
    val buttonShadow: Color,
    /** Hairlines between rows and the unlit part of meters. */
    val divider: Color,
    /** Links, selected labels and the text of secondary buttons. */
    val accent: Color,
    /** Quiet blue fill: progress tracks, rows and notes inside a card. */
    val tint: Color,
    /** Glow around titles that sit on a scene. */
    val halo: Color,
    val price: Color,
    val error: Color,
    val sky: TagTone,
    val mint: TagTone,
    val lilac: TagTone,
    val peach: TagTone,
    val blush: TagTone,
)

val LightToeicColors =
    ToeicColors(
        isDark = false,
        ink = Color(0xFF0A2045),
        inkSoft = Color(0xFF304568),
        page = Color(0xFFEAF5FF),
        grid = Color(0xFFD5E9F9),
        card = Color(0xFFFFFFFF),
        line = Color(0xFF0A2045),
        shadow = Color(0xFF9CC6E8),
        buttonShadow = Color(0xFF0A2045),
        divider = Color(0xFFC6DCEE),
        accent = Color(0xFF1467C2),
        tint = Color(0xFFE3F0FF),
        halo = Color(0xFFFFFFFF),
        price = Color(0xFF12804A),
        error = Color(0xFFA8323D),
        sky = TagTone(container = Color(0xFFD6ECFF), content = Color(0xFF0E5CAF)),
        mint = TagTone(container = Color(0xFFD3F4E8), content = Color(0xFF0E6E52)),
        lilac = TagTone(container = Color(0xFFEAE4FF), content = Color(0xFF5B3FC4)),
        peach = TagTone(container = Color(0xFFFFE6D3), content = Color(0xFF9A4A0C)),
        blush = TagTone(container = Color(0xFFFFD9DC), content = Color(0xFFA8323D)),
    )

val DarkToeicColors =
    ToeicColors(
        isDark = true,
        ink = Color(0xFFEEF4FF),
        inkSoft = Color(0xFFB9CAE8),
        page = Color(0xFF0B1530),
        grid = Color(0xFF142244),
        card = Color(0xFF17274D),
        line = Color(0xFF7FA0D6),
        shadow = Color(0xFF040917),
        buttonShadow = Color(0xFF7FA0D6),
        divider = Color(0xFF34497A),
        accent = Color(0xFF8CC4FF),
        tint = Color(0xFF22376A),
        halo = Color(0xFF0B1530),
        price = Color(0xFF7FE0AB),
        error = Color(0xFFFFB9C0),
        sky = TagTone(container = Color(0xFF1C3F70), content = Color(0xFFA9D6FF)),
        mint = TagTone(container = Color(0xFF12483C), content = Color(0xFF8FE6C6)),
        lilac = TagTone(container = Color(0xFF35296B), content = Color(0xFFCFC2FF)),
        peach = TagTone(container = Color(0xFF54331C), content = Color(0xFFFFCB9E)),
        blush = TagTone(container = Color(0xFF5A2431), content = Color(0xFFFFB9C0)),
    )

/** The palette of the current theme, provided by [ToeicSpaceTheme]. */
val LocalToeicColors = staticCompositionLocalOf { LightToeicColors }

package com.toeicspace.android.core.ui.theme

import androidx.compose.foundation.background
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The page a news article is printed on. It has its own ink, apart from the app's colours: the
 * classic pages look like newsprint, the modern ones like the rest of the app.
 */
@Immutable
data class ReaderPaper(
    val isClassic: Boolean,
    val isDark: Boolean,
    val background: Color,
    val sheet: Color,
    val ink: Color,
    val inkSoft: Color,
    val rule: Color,
    /** The topic above a headline and "Đã đọc". */
    val kicker: Color,
    /** The dotted line under a word worth learning. */
    val mark: Color,
)

object ReaderPapers {
    val Classic =
        ReaderPaper(
            isClassic = true,
            isDark = false,
            background = Color(0xFFF7F5F0),
            sheet = Color(0xFFFFFFFF),
            ink = Color(0xFF1C1B1A),
            inkSoft = Color(0xFF57534D),
            rule = Color(0xFF1C1B1A),
            kicker = Color(0xFF9A2531),
            mark = Color(0xFF1467C2),
        )
    val ClassicDark =
        ReaderPaper(
            isClassic = true,
            isDark = true,
            background = Color(0xFF1A2130),
            sheet = Color(0xFF232B3B),
            ink = Color(0xFFECE8DD),
            inkSoft = Color(0xFFB7BDC9),
            rule = Color(0xFF8C95A6),
            kicker = Color(0xFFFFA79C),
            mark = Color(0xFF8CC4FF),
        )
    val Modern =
        ReaderPaper(
            isClassic = false,
            isDark = false,
            background = Color(0xFFFFFFFF),
            sheet = Color(0xFFFFFFFF),
            ink = Color(0xFF0A2045),
            inkSoft = Color(0xFF3F5273),
            rule = Color(0xFFC9DCF0),
            kicker = Color(0xFF0E5CAF),
            mark = Color(0xFF1467C2),
        )
    val ModernDark =
        ReaderPaper(
            isClassic = false,
            isDark = true,
            background = Color(0xFF111B33),
            sheet = Color(0xFF17223D),
            ink = Color(0xFFEEF4FF),
            inkSoft = Color(0xFFB9CAE8),
            rule = Color(0xFF33476F),
            kicker = Color(0xFFA9D6FF),
            mark = Color(0xFF8CC4FF),
        )

    fun of(
        isClassic: Boolean,
        isDark: Boolean,
    ): ReaderPaper =
        when {
            isClassic && isDark -> ClassicDark
            isClassic -> Classic
            isDark -> ModernDark
            else -> Modern
        }
}

val LocalReaderPaper = staticCompositionLocalOf { ReaderPapers.Classic }

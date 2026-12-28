package com.toeicspace.android.core.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.TextUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TypeTest {
    private val titles =
        with(ToeicSpaceTypography) {
            listOf(
                displayLarge,
                displayMedium,
                displaySmall,
                headlineLarge,
                headlineMedium,
                headlineSmall,
                titleLarge,
            )
        }
    private val texts =
        with(ToeicSpaceTypography) {
            listOf(
                titleMedium,
                titleSmall,
                bodyLarge,
                bodyMedium,
                bodySmall,
                labelLarge,
                labelMedium,
                labelSmall,
            )
        }

    private val TextStyle.hasNoSpacing: Boolean
        get() = letterSpacing == TextUnit.Unspecified || letterSpacing.value == 0f

    @Test
    fun `titles use Baloo 2 and all other Material styles Be Vietnam Pro`() {
        assertTrue(titles.all { it.fontFamily == Baloo2 })
        assertTrue(texts.all { it.fontFamily == BeVietnamPro })
    }

    @Test
    fun `no style spreads its letters`() {
        assertTrue((titles + texts).all { it.hasNoSpacing })
    }

    @Test
    fun `translations are italic and smaller than the line above`() {
        val translation = AppTextStyles.Translation
        assertEquals(FontStyle.Italic, translation.fontStyle)
        assertTrue(translation.fontSize.value < ToeicSpaceTypography.bodyMedium.fontSize.value)
        val small = AppTextStyles.TranslationSmall
        assertEquals(FontStyle.Italic, small.fontStyle)
        assertTrue(small.fontSize.value < AppTextStyles.ReadingBody.fontSize.value)
    }
}

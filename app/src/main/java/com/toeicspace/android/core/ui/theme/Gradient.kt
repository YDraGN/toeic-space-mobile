package com.toeicspace.android.core.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/*
 * All gradients stay the same in both themes: they always carry white text.
 */

/** Primary buttons, selected chips and progress: mostly blue, so the label keeps its contrast. */
val BrandGradientBrush =
    Brush.horizontalGradient(
        0f to BrandBlue,
        0.52f to BrandBlue,
        0.88f to BrandViolet,
        1f to lerp(BrandViolet, BrandPink, 0.43f),
    )

/** The same colors across a round shape, such as the raised middle tab. */
val BrandDiagonalBrush =
    Brush.linearGradient(
        0.2f to BrandBlue,
        0.78f to BrandViolet,
        1f to lerp(BrandViolet, BrandPink, 0.69f),
    )

/** The floating key: warm, so that it stands out from the blue pages in both themes. */
val FloatingKeyBrush = Brush.linearGradient(listOf(Color(0xFFD9480F), Color(0xFFEE6C2B)))

/** One color per subject, for hero cards: dark where the white text starts. */
object HeroBrushes {
    val Blue = hero(Color(0xFF14357F), Color(0xFF1467C2), 0.78f, Color(0xFF1D80CA))
    val Green = hero(Color(0xFF0C4A3A), Color(0xFF1B7A5A), 0.8f, Color(0xFF2C8E6A))
    val Purple = hero(Color(0xFF5B3FC4), Color(0xFF8450C4), 0.7f, Color(0xFFB266B7))
    val Coral = hero(Color(0xFF8E2B3C), Color(0xFFC0486A), 0.75f, Color(0xFFD26381))
    val Teal = hero(Color(0xFF0B3F5C), Color(0xFF0C6F80), 0.75f, Color(0xFF208F92))
    val Orange = hero(Color(0xFF7A3410), Color(0xFFB4531A), 0.78f, Color(0xFFC96C34))

    private fun hero(
        start: Color,
        middle: Color,
        middleStop: Float,
        end: Color,
    ): Brush = Brush.linearGradient(0f to start, middleStop to middle, 1f to end)
}

/** The dark start of each hero, for the label of the white button on it. */
object HeroInks {
    val Blue = Color(0xFF14357F)
    val Purple = Color(0xFF5B3FC4)
    val Coral = Color(0xFF8E2B3C)
    val Orange = Color(0xFF7A3410)
    val Green = Color(0xFF14533C)
    val Teal = Color(0xFF0B3F5C)
}

/**
 * Covers for courses without a thumbnail. Each course keeps one of these for good (picked from its
 * id), so a long catalog alternates colors instead of repeating one blue tile.
 */
val CourseCoverBrushes: List<Brush> =
    with(HeroBrushes) { listOf(Blue, Coral, Teal, Purple, Orange, Green) }

/** Empty avatars: the mascot sits on this pearly wash. */
val AvatarBrush =
    Brush.linearGradient(
        0.2f to Color(0xFFD6F0FF),
        0.65f to Color(0xFFE4DEFF),
        1f to Color(0xFFFFDCE6),
    )

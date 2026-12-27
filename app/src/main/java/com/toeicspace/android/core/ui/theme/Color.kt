package com.toeicspace.android.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/*
 * Colors that follow the theme. They read [LocalToeicColors], so they only work in composables;
 * drawing code captures them in a local first.
 */

private val colors: ToeicColors
    @Composable @ReadOnlyComposable
    get() = LocalToeicColors.current

/** Main text and icons. */
val OceanicInk: Color
    @Composable @ReadOnlyComposable
    get() = colors.ink

/** Secondary text. */
val InkSoft: Color
    @Composable @ReadOnlyComposable
    get() = colors.inkSoft

/** Hints, timestamps and helper text. */
val HintText: Color
    @Composable @ReadOnlyComposable
    get() = colors.inkSoft

/** Links, selected labels and icons that act. */
val AccentBlue: Color
    @Composable @ReadOnlyComposable
    get() = colors.accent

/** Deep blue text and icons on a pale fill. */
val SeaDeep: Color
    @Composable @ReadOnlyComposable
    get() = colors.sky.content

/** Outline of cards, bars, buttons and fields. */
val CardBorder: Color
    @Composable @ReadOnlyComposable
    get() = colors.line

/** Hairline between rows, unselected outlines and the unlit part of meters. */
val SubtleBorder: Color
    @Composable @ReadOnlyComposable
    get() = colors.divider

/** Fill of cards, sheets, bars and fields. */
val CardSurface: Color
    @Composable @ReadOnlyComposable
    get() = colors.card

/** Quiet blue fill for rows, notes and stat strips inside a card. */
val QuietFill: Color
    @Composable @ReadOnlyComposable
    get() = colors.tint

/** Border and label of a field whose value passed its live check. */
val ValidBorder: Color
    @Composable @ReadOnlyComposable
    get() = colors.mint.content

val BrandDestructive: Color
    @Composable @ReadOnlyComposable
    get() = colors.error

/** Course prices: green like the web catalog, the loudest text on a card. */
val PriceGreen: Color
    @Composable @ReadOnlyComposable
    get() = colors.price

val SkyTone: TagTone
    @Composable @ReadOnlyComposable
    get() = colors.sky

val BlushTone: TagTone
    @Composable @ReadOnlyComposable
    get() = colors.blush

val MintTone: TagTone
    @Composable @ReadOnlyComposable
    get() = colors.mint

val LilacTone: TagTone
    @Composable @ReadOnlyComposable
    get() = colors.lilac

val PeachTone: TagTone
    @Composable @ReadOnlyComposable
    get() = colors.peach

/** Tones cycled through by lists of tags such as a course's skills. */
val TagTones: List<TagTone>
    @Composable @ReadOnlyComposable
    get() = with(colors) { listOf(sky, lilac, mint, peach, blush) }

/** Level meter colors: they climb from calm green to warm coral, apart from the exam hues. */
val LevelBeginner: Color
    @Composable @ReadOnlyComposable
    get() = colors.mint.content

val LevelIntermediate: Color
    @Composable @ReadOnlyComposable
    get() = colors.lilac.content

val LevelAdvanced: Color
    @Composable @ReadOnlyComposable
    get() = colors.blush.content

/*
 * Fixed colors: artwork, gradients and the text on them look the same in both themes.
 */

val SunlitGold = Color(0xFFE3C23B)
val CoralBadge = Color(0xFFFF9092)
val SeaTurquoise = Color(0xFF22B5E1)

/** Count on the bell and other alerts, with white text. */
val AlertBadge = Color(0xFFC5303F)

/** Deep blue fill that carries white or gold content. */
val DeepSeaFill = Color(0xFF0E5CAF)

/** Deep navy: text on gold, and outlines around artwork. */
val NightSea = Color(0xFF15307A)

/** Text, lines and dots on hero gradients, and the label of primary buttons. */
val OnHero = Color.White

/** The big number on a hero card. */
val SunlitOnHero = Color(0xFFFFE27A)

/** Navy film on a hero card: keeps the content on it readable where the gradient turns light. */
val HeroWeekTint = Color(0xFF0A2045).copy(alpha = 0.38f)

/** Script tagline on the hero: the brand script is too thin to read in plain white. */
val TaglineCream = Color(0xFFFFF1C2)

/** The learner's mascot sits on this disc in the streak week. */
val MascotDisc = Color(0xFFFFF4DC)

/** White bands drawn over a gradient or a scene. */
val WaveFoam = Color.White

/** The three colors of the brand gradient. */
val BrandBlue = Color(0xFF1467C2)
val BrandViolet = Color(0xFF8475CC)
val BrandPink = Color(0xFFF08FA6)

/** The pearl that rides on progress bars. */
val PearlLight = Color(0xFFFFFFFF)
val PearlMid = Color(0xFFF4ECFF)
val PearlEdge = Color(0xFFC9D8F6)

/** Behind a video, letterboxing included, and the whole screen in fullscreen playback. */
val VideoBackdrop = Color(0xFF000000)

/** Material roles filled from [ToeicColors], so Material components match the custom ones. */
internal fun ToeicColors.toColorScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent,
        onPrimary = if (isDark) page else OnHero,
        primaryContainer = sky.container,
        onPrimaryContainer = sky.content,
        secondary = sky.content,
        onSecondary = if (isDark) page else OnHero,
        secondaryContainer = sky.container,
        onSecondaryContainer = sky.content,
        tertiary = lilac.content,
        onTertiary = if (isDark) page else OnHero,
        tertiaryContainer = lilac.container,
        onTertiaryContainer = lilac.content,
        background = page,
        onBackground = ink,
        surface = card,
        onSurface = ink,
        surfaceVariant = tint,
        onSurfaceVariant = inkSoft,
        surfaceContainerLowest = card,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = card,
        surfaceContainerHighest = tint,
        inverseSurface = ink,
        inverseOnSurface = page,
        inversePrimary = sky.container,
        outline = line,
        outlineVariant = divider,
        error = error,
        onError = if (isDark) page else OnHero,
        errorContainer = blush.container,
        onErrorContainer = blush.content,
    )
}

/** Blocks of a finished answer in a row of answers: right and wrong, in both themes. */
val MarkGreen = Color(0xFF2E9A6B)
val MarkRed = Color(0xFFD0485A)

/** One color per TOEIC stage of the dictation map, taken from its painting. */
val MapStageColors =
    listOf(
        Color(0xFF2E7A57),
        Color(0xFF37548F),
        Color(0xFF7A6440),
        Color(0xFF9D4B70),
        Color(0xFF2F4680),
    )

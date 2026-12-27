package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.HeroWeekTint
import com.toeicspace.android.core.ui.theme.LightToeicColors
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceShapes
import com.toeicspace.android.core.ui.theme.hardShadow

/**
 * The loud card at the top of a tab: white text on one of [HeroBrushes]. It looks the same in both
 * themes. Put [HeroButton] and [HeroOutlineButton] on it, not the page's buttons.
 */
@Composable
fun HeroCard(
    brush: Brush,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(Spacing.md),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = ToeicSpaceShapes.large
    CompositionLocalProvider(LocalContentColor provides OnHero) {
        Column(
            modifier =
                modifier
                    .fillMaxWidth()
                    .hardShadow(shape)
                    .clip(shape)
                    .background(brush)
                    .border(Dimens.strokeThin, CardBorder, shape)
                    .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
            content = content,
        )
    }
}

/** Main action on a [HeroCard]: white, with the label in a deep shade of the card ([contentColor]). */
@Composable
fun HeroButton(
    text: String,
    onClick: () -> Unit,
    contentColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    ButtonFrame(
        text = text,
        onClick = onClick,
        shape = ToeicSpaceShapes.small,
        background = SolidColor(LightToeicColors.card),
        contentColor = contentColor,
        borderColor = LightToeicColors.line,
        lipColor = LightToeicColors.line,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
    )
}

/** Second action on a [HeroCard]: a navy film with a white outline, lying flat. */
@Composable
fun HeroOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    ButtonFrame(
        text = text,
        onClick = onClick,
        shape = ToeicSpaceShapes.small,
        background = SolidColor(HeroWeekTint),
        contentColor = OnHero,
        borderColor = OnHero,
        lipColor = Color.Transparent,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
    )
}

@ThemePreviews
@Composable
private fun HeroCardPreview() {
    PreviewTheme {
        HeroCard(brush = HeroBrushes.Coral, modifier = Modifier.padding(Spacing.md)) {
            Text(text = "Phòng thi thử", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Đủ 7 part, có giờ, xem điểm ngay khi nộp.",
                style = MaterialTheme.typography.bodySmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.smd)) {
                HeroButton(
                    text = "Vào thi",
                    onClick = {},
                    contentColor = LightToeicColors.blush.content,
                    modifier = Modifier.weight(1f),
                )
                HeroOutlineButton(
                    text = "Luyện từng part",
                    onClick = {},
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

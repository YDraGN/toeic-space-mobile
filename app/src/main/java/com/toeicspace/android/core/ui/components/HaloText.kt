package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.Spacing

/** Twice the visible outline: the glyph covers the inner half of the stroke. */
private val HaloStroke = 4.dp
private val HaloDrop = 2.dp

/** Title on a scene: outlined in the page color, so it stays readable over any painting. */
@Composable
fun HaloText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = AppTextStyles.PageTitle,
    maxLines: Int = Int.MAX_VALUE,
    color: Color = LocalToeicColors.current.ink,
    haloColor: Color = LocalToeicColors.current.halo,
) {
    val stroke =
        with(LocalDensity.current) { Stroke(width = HaloStroke.toPx(), join = StrokeJoin.Round) }
    val halo = style.copy(color = haloColor, drawStyle = stroke)
    Box(modifier = modifier) {
        // Decoration only: a screen reader hears the title once, from the text on top.
        Text(
            text = text,
            style = halo,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.offset(y = HaloDrop).clearAndSetSemantics {},
        )
        Text(
            text = text,
            style = halo,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clearAndSetSemantics {},
        )
        Text(
            text = text,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@ThemePreviews
@Composable
private fun HaloTextPreview() {
    PreviewTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            HaloText(text = "Góc luyện tập", style = AppTextStyles.ScreenTitle)
            HaloText(text = "Sổ từ của tôi")
        }
    }
}

package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.Spacing

private val BarMaxWidth = 760.dp

/** The white strip under a page that keeps its main buttons in reach. */
@Composable
fun BottomActionBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = LocalToeicColors.current
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .background(colors.card)
                .drawBehind {
                    val stroke = Dimens.strokeThin.toPx()
                    drawLine(
                        color = colors.line,
                        start = Offset(0f, stroke / 2),
                        end = Offset(size.width, stroke / 2),
                        strokeWidth = stroke,
                    )
                }.navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier =
                Modifier
                    .widthIn(max = BarMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.md, vertical = Spacing.smd),
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@ThemePreviews
@Composable
private fun BottomActionBarPreview() {
    PreviewTheme {
        BottomActionBar {
            SecondaryButton(text = "Xem đáp án", onClick = {}, modifier = Modifier.weight(1f))
            PrimaryButton(text = "Kiểm tra", onClick = {}, modifier = Modifier.weight(1f))
        }
    }
}

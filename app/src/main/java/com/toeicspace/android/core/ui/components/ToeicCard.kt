package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceShapes
import com.toeicspace.android.core.ui.theme.hardShadow

private val DashedRadius = 18.dp
private val DashOn = 6.dp
private val DashOff = 4.dp

/**
 * Content card used for sections inside pages: outlined, with a hard shadow. Clickable when
 * [onClick] is set. [itemSpacing] is the gap between children; lists that draw their own dividers
 * pass 0. Rows of a list set [raised] to false: a stack of shadows would be noise.
 */
@Composable
fun ToeicCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentPadding: PaddingValues = PaddingValues(Spacing.md),
    itemSpacing: Dp = Spacing.smd,
    raised: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = ToeicSpaceShapes.medium
    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(itemSpacing),
            content = content,
        )
    }
    val cardModifier = if (raised) modifier.hardShadow(shape) else modifier
    val border = BorderStroke(Dimens.strokeThin, CardBorder)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = cardModifier,
            shape = shape,
            color = containerColor,
            border = border,
            content = body,
        )
    } else {
        Surface(
            modifier = cardModifier,
            shape = shape,
            color = containerColor,
            border = border,
            content = body,
        )
    }
}

/** A flat card with a dashed outline: a part of the page that is missing or still empty. */
@Composable
fun DashedCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(Spacing.smd),
    content: @Composable ColumnScope.() -> Unit,
) {
    val line = CardBorder
    Column(
        modifier =
            modifier
                .background(CardSurface, ToeicSpaceShapes.medium)
                .drawBehind {
                    val stroke = Dimens.strokeThin.toPx()
                    drawRoundRect(
                        color = line,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        cornerRadius = CornerRadius(DashedRadius.toPx() - stroke / 2),
                        style =
                            Stroke(
                                width = stroke,
                                pathEffect =
                                    PathEffect.dashPathEffect(
                                        floatArrayOf(DashOn.toPx(), DashOff.toPx()),
                                    ),
                            ),
                    )
                }.padding(contentPadding),
        content = content,
    )
}

@ThemePreviews
@Composable
private fun ToeicCardPreview() {
    PreviewTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            ToeicCard(modifier = Modifier.fillMaxWidth()) {
                Text(text = "TOEIC 650 tối T7", style = MaterialTheme.typography.titleMedium)
                Text(text = "Giáo viên Lê Thu Hà", style = MaterialTheme.typography.bodySmall)
            }
            ToeicCard(modifier = Modifier.fillMaxWidth(), raised = false, onClick = {}) {
                Text(text = "Sổ từ của tôi", style = MaterialTheme.typography.titleSmall)
            }
            DashedCard(modifier = Modifier.fillMaxWidth()) {
                Text(text = "Chưa tải được bài tập")
            }
        }
    }
}

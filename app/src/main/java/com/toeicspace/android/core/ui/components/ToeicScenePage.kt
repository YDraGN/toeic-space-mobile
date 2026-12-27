package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.SheetShape
import com.toeicspace.android.core.ui.theme.Spacing

/** Where the sheet starts, status bar included. The header grows past it at large font sizes. */
private val HeaderMinHeight = 196.dp
private val SheetRadius = 26.dp

/** Height of the scene as painted, before the sheet covers its foot. */
private val SceneOverlap = 40.dp
private val TitlePillPadding = 12.dp
private val ShadeHeight = 64.dp

/**
 * The page layout of the game: a painted [scene] at the top with [header] on it, and the content on
 * a sheet of squared paper that covers its foot. While the keyboard is open the scene folds away,
 * so a form keeps the room it needs.
 */
@Composable
fun ToeicScenePage(
    scene: ToeicScene,
    header: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val isTyping = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    Column(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            SceneImage(scene = scene, modifier = Modifier.matchParentSize())
            StatusBarShade()
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (isTyping) 0.dp else HeaderMinHeight)
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                            ),
                        ).padding(horizontal = Spacing.smd, vertical = Spacing.smd),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                content = header,
            )
        }
        Box(modifier = Modifier.fillMaxWidth().weight(1f).sceneSheet(), content = content)
    }
}

/** The dark theme has white status bar icons, which a bright sky would swallow. */
@Composable
private fun StatusBarShade() {
    val colors = LocalToeicColors.current
    if (!colors.isDark) return
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(ShadeHeight)
                .background(Brush.verticalGradient(listOf(colors.page, Color.Transparent))),
    )
}

/** Fills the header and reaches below it, under the rounded corners of the sheet. */
@Composable
private fun SceneImage(
    scene: ToeicScene,
    modifier: Modifier,
) {
    Image(
        painter = painterResource(id = scene.imageRes),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = Alignment.BottomCenter,
        modifier =
            modifier.layout { measurable, constraints ->
                val height = constraints.maxHeight + SceneOverlap.roundToPx()
                val placeable =
                    measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
            },
    )
}

/** Squared paper with rounded top corners and an ink line along its top edge. */
@Composable
private fun Modifier.sceneSheet(): Modifier {
    val line = LocalToeicColors.current.line
    return this
        .clip(SheetShape)
        .pageBackground()
        .drawWithContent {
            drawContent()
            // The outline runs past the sides and the bottom, so only its top part shows.
            val stroke = Dimens.strokeThin.toPx()
            val radius = SheetRadius.toPx()
            drawSheetEdge(line, stroke, radius)
        }
}

private fun DrawScope.drawSheetEdge(
    color: Color,
    stroke: Float,
    radius: Float,
) {
    val inset = stroke / 2
    val path =
        Path().apply {
            moveTo(inset, radius)
            quadraticTo(inset, inset, radius, inset)
            lineTo(size.width - radius, inset)
            quadraticTo(size.width - inset, inset, size.width - inset, radius)
        }
    drawPath(path, color, style = Stroke(stroke))
}

/** Header row of a page opened from a tab: back key, title on the scene, then [actions]. */
@Composable
fun SceneTopBar(
    title: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToeicIconButton(
            onClick = onBackClick,
            contentDescription = stringResource(id = R.string.common_action_back),
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_left),
                contentDescription = null,
            )
        }
        HaloText(text = title, modifier = Modifier.weight(1f).semantics { heading() })
        actions()
    }
}

/** Big tab title on the scene, with a short note in a pill below it. */
@Composable
fun SceneTitle(
    title: String,
    modifier: Modifier = Modifier,
    note: String? = null,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.space2)) {
        HaloText(
            text = title,
            style = AppTextStyles.ScreenTitle,
            modifier = Modifier.semantics { heading() },
        )
        if (note != null) {
            val colors = LocalToeicColors.current
            Text(
                text = note,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink,
                modifier =
                    Modifier
                        .background(colors.card, PillShape)
                        .border(Dimens.strokeSoft, colors.line, PillShape)
                        .padding(horizontal = TitlePillPadding, vertical = Spacing.xs),
            )
        }
    }
}

@ScreenPreviews
@Composable
private fun ToeicScenePagePreview() {
    PreviewTheme {
        ToeicScenePage(
            scene = ToeicScene.WATCHTOWER,
            header = {
                SceneTopBar(title = "Sổ từ của tôi", onBackClick = {})
                SceneTitle(title = "Sổ tay từ", note = "Đã ôn 12 từ hôm nay")
            },
        ) {
            Text(text = "Nội dung", modifier = Modifier.padding(Spacing.md))
        }
    }
}

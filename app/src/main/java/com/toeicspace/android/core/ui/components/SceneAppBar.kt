package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.Spacing

/** Header of a page to read or play in, where the content needs the height. */
private val CompactHeaderMinHeight = 84.dp

/**
 * A painted header for the `topBar` of a Scaffold whose page has [pageBackground]. The scene ends
 * in the round corners of the sheet below it, and the content scrolls up to that edge. A [compact]
 * header is only as tall as its row, for pages to read or play in.
 */
@Composable
fun SceneHeader(
    scene: ToeicScene,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val line = LocalToeicColors.current.line
    val minHeight =
        when {
            isSceneFolded() -> 0.dp
            compact -> CompactHeaderMinHeight
            else -> HeaderMinHeight
        }
    Box(modifier = modifier.fillMaxWidth()) {
        SceneImage(
            scene = scene,
            modifier =
                Modifier.matchParentSize().drawWithContent {
                    // The corners reach below the header, beside the first lines of the content.
                    val edge = sheetEdge(size.width, size.height, SheetRadius.toPx())
                    val sky = sheetEdge(size.width, size.height, SheetRadius.toPx())
                    sky.lineTo(size.width, 0f)
                    sky.lineTo(0f, 0f)
                    sky.close()
                    clipPath(sky) { this@drawWithContent.drawContent() }
                    drawPath(edge, line, style = Stroke(Dimens.strokeThin.toPx()))
                },
        )
        StatusBarShade()
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                        ),
                    ).padding(horizontal = Spacing.smd, vertical = Spacing.smd),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            content = content,
        )
    }
}

/** [SceneHeader] with the usual row: back key, [title] and [actions]. */
@Composable
fun SceneAppBar(
    title: String,
    onBackClick: () -> Unit,
    scene: ToeicScene,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    compact: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    SceneHeader(scene = scene, modifier = modifier, compact = compact) {
        SceneTopBar(
            title = title,
            onBackClick = onBackClick,
            subtitle = subtitle,
            actions = actions,
        )
    }
}

@ScreenPreviews
@Composable
private fun SceneAppBarPreview() {
    PreviewTheme {
        Scaffold(
            modifier = Modifier.pageBackground(),
            containerColor = Color.Transparent,
            topBar = {
                SceneAppBar(
                    title = "Ngữ pháp",
                    onBackClick = {},
                    scene = ToeicScene.WATCHTOWER,
                )
            },
        ) { padding ->
            Text(text = "Nội dung", modifier = Modifier.padding(padding).padding(Spacing.md))
        }
    }
}

@ScreenPreviews
@Composable
private fun SceneAppBarCompactPreview() {
    PreviewTheme {
        Scaffold(
            modifier = Modifier.pageBackground(),
            containerColor = Color.Transparent,
            topBar = {
                SceneAppBar(
                    title = "Màn 4 · Câu 7",
                    subtitle = "Chặng 1 · Nâng cao",
                    onBackClick = {},
                    scene = ToeicScene.WINDMILL,
                    compact = true,
                )
            },
        ) { padding ->
            Text(text = "Nội dung", modifier = Modifier.padding(padding).padding(Spacing.md))
        }
    }
}

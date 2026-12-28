package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.theme.LocalToeicColors

private val GridStep = 24.dp
private val GridStroke = 1.dp

/** Squared notebook paper behind every page. */
fun Modifier.pageBackground(): Modifier = this then PageBackgroundElement

private data object PageBackgroundElement : ModifierNodeElement<PageBackgroundNode>() {
    override fun create() = PageBackgroundNode()

    override fun update(node: PageBackgroundNode) = Unit

    override fun InspectorInfo.inspectableProperties() {
        name = "pageBackground"
    }
}

private class PageBackgroundNode :
    Modifier.Node(),
    DrawModifierNode,
    CompositionLocalConsumerModifierNode {
    override fun ContentDrawScope.draw() {
        val colors = currentValueOf(LocalToeicColors)
        drawRect(colors.page)
        val step = GridStep.toPx()
        val stroke = GridStroke.toPx()
        var x = 0f
        while (x < size.width) {
            drawLine(colors.grid, Offset(x, 0f), Offset(x, size.height), stroke)
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(colors.grid, Offset(0f, y), Offset(size.width, y), stroke)
            y += step
        }
        drawContent()
    }
}

@ThemePreviews
@Composable
private fun PageBackgroundPreview() {
    PreviewTheme {
        Box(modifier = Modifier.fillMaxSize().pageBackground())
    }
}

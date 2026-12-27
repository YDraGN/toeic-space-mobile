package com.toeicspace.android.core.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * The flat shadow of the game style: the [shape] drawn again, moved right and down, with no blur.
 * It sits outside the bounds, so put it before any `clip`. [color] defaults to the theme's shadow.
 */
fun Modifier.hardShadow(
    shape: Shape,
    offsetX: Dp = 4.dp,
    offsetY: Dp = 5.dp,
    color: Color = Color.Unspecified,
): Modifier = this then HardShadowElement(shape, offsetX, offsetY, color)

private data class HardShadowElement(
    val shape: Shape,
    val offsetX: Dp,
    val offsetY: Dp,
    val color: Color,
) : ModifierNodeElement<HardShadowNode>() {
    override fun create() = HardShadowNode(shape, offsetX, offsetY, color)

    override fun update(node: HardShadowNode) = node.update(shape, offsetX, offsetY, color)

    override fun InspectorInfo.inspectableProperties() {
        name = "hardShadow"
        properties["shape"] = shape
        properties["offsetX"] = offsetX
        properties["offsetY"] = offsetY
        properties["color"] = color
    }
}

private class HardShadowNode(
    private var shape: Shape,
    private var offsetX: Dp,
    private var offsetY: Dp,
    private var color: Color,
) : Modifier.Node(),
    DrawModifierNode,
    CompositionLocalConsumerModifierNode {
    private var outline: Outline? = null
    private var outlineSize = Size.Unspecified
    private var outlineDirection: LayoutDirection? = null

    fun update(
        shape: Shape,
        offsetX: Dp,
        offsetY: Dp,
        color: Color,
    ) {
        this.shape = shape
        this.offsetX = offsetX
        this.offsetY = offsetY
        this.color = color
        outline = null
    }

    override fun ContentDrawScope.draw() {
        val current =
            outline?.takeIf { size == outlineSize && layoutDirection == outlineDirection }
                ?: shape.createOutline(size, layoutDirection, this).also {
                    outline = it
                    outlineSize = size
                    outlineDirection = layoutDirection
                }
        val fill = color.takeOrElse { currentValueOf(LocalToeicColors).shadow }
        translate(left = offsetX.toPx(), top = offsetY.toPx()) { drawOutline(current, fill) }
        drawContent()
    }
}

package com.toeicspace.android.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.Spacing

private const val DISABLED_ALPHA = 0.5f
private const val PRESS_MILLIS = 80
internal const val BUTTON_MAX_LINES = 3

/** How far a button stands above the page; pressing it sinks it by almost all of that. */
internal val ButtonLip = 4.dp

/** Lip of the 44dp keys: icon buttons and small text buttons. */
internal val SmallKeyLip = 3.dp
private val PressTravel = 3.dp

/**
 * Makes an element look and act like a key of the game: outlined, standing on a [lipColor] lip,
 * and sinking into it while pressed. The lip hangs below the bounds, like the shadow of a card.
 */
@Composable
internal fun Modifier.gameKey(
    onClick: () -> Unit,
    shape: Shape,
    background: Brush,
    borderColor: Color,
    lipColor: Color,
    enabled: Boolean = true,
    dimmed: Boolean = !enabled,
    lip: Dp = ButtonLip,
    role: Role = Role.Button,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(durationMillis = PRESS_MILLIS),
        label = "KeyPress",
    )
    val travel = if (lip < PressTravel) lip else PressTravel
    return this
        .graphicsLayer {
            translationY = press * travel.toPx()
            alpha = if (dimmed) DISABLED_ALPHA else 1f
        }.drawBehind {
            // A see-through button would show its own lip, so a dimmed one lies flat.
            if (!dimmed) {
                translate(top = lip.toPx() - press * travel.toPx()) {
                    drawOutline(shape.createOutline(size, layoutDirection, this), lipColor)
                }
            }
        }.clip(shape)
        .background(background)
        .border(Dimens.strokeThin, borderColor, shape)
        .clickable(
            enabled = enabled,
            role = role,
            interactionSource = interactionSource,
            // Sinking is the feedback; a ripple on top would only blur the outline.
            indication = null,
            onClick = onClick,
        )
}

/** Shared body of the text buttons: icon or spinner, a label that wraps, trailing icon. */
@Composable
internal fun ButtonFrame(
    text: String,
    onClick: () -> Unit,
    shape: Shape,
    background: Brush,
    contentColor: Color,
    borderColor: Color,
    lipColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    minHeight: Dp = Dimens.buttonHeight,
    lip: Dp = ButtonLip,
    contentPadding: PaddingValues =
        PaddingValues(horizontal = Spacing.space18, vertical = Spacing.sm),
    iconGap: Dp = Spacing.sm,
    maxLines: Int = BUTTON_MAX_LINES,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier =
            modifier
                .heightIn(min = minHeight)
                .gameKey(
                    onClick = onClick,
                    shape = shape,
                    background = background,
                    borderColor = borderColor,
                    lipColor = lipColor,
                    enabled = enabled && !isLoading,
                    dimmed = !enabled,
                    lip = lip,
                ).padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(Spacing.space18),
                    strokeWidth = Dimens.strokeThin,
                    color = contentColor,
                )
                Spacer(modifier = Modifier.width(iconGap))
            } else if (leadingIcon != null) {
                leadingIcon()
                Spacer(modifier = Modifier.width(iconGap))
            }
            ButtonLabel(
                text = text,
                maxLines = maxLines,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (!isLoading && trailingIcon != null) {
                Spacer(modifier = Modifier.width(iconGap))
                trailingIcon()
            }
        }
    }
}

/** Up to three lines by default, so that large font scales do not cut the label. */
@Composable
private fun ButtonLabel(
    text: String,
    maxLines: Int,
    modifier: Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = LocalContentColor.current,
        textAlign = TextAlign.Center,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

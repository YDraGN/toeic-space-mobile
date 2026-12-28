package com.toeicspace.android.core.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.FloatingKeyBrush
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The key with room for its lip, so that fading does not cut the lip off. */
private val KeyArea = 56.dp

/** Starts above the corner where long lists show their [ScrollToTopButton]. */
private const val START_HEIGHT = 0.7f
private const val IDLE_MILLIS = 3_000L
private const val IDLE_ALPHA = 0.7f

/**
 * An icon key floating over a page, in a warm color of its own so that it is not overlooked. The learner drags it out of the way; let go, it moves to the
 * nearer side of the page and stays there. Left alone for a while it fades a little until it is
 * touched again. Put it last in the Box of the page: it fills the box, and touches beside the key
 * reach what lies below.
 */
@Composable
fun FloatingKey(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val keyArea = with(LocalDensity.current) { KeyArea.toPx() }
        val reach =
            Offset(
                x = (constraints.maxWidth - keyArea).coerceAtLeast(0f),
                y = (constraints.maxHeight - keyArea).coerceAtLeast(0f),
            )
        // Kept as a side and a share of the height, which hold for any window size.
        var isOnLeft by rememberSaveable { mutableStateOf(false) }
        var heightShare by rememberSaveable { mutableFloatStateOf(START_HEIGHT) }
        val spot =
            remember(reach) {
                Animatable(
                    Offset(if (isOnLeft) 0f else reach.x, heightShare * reach.y),
                    Offset.VectorConverter,
                )
            }
        var touches by remember { mutableIntStateOf(0) }
        var isDragging by remember(reach) { mutableStateOf(false) }
        var isIdle by remember { mutableStateOf(false) }
        LaunchedEffect(touches, isDragging) {
            isIdle = false
            if (isDragging) return@LaunchedEffect
            delay(IDLE_MILLIS)
            isIdle = true
        }
        val alpha by animateFloatAsState(if (isIdle) IDLE_ALPHA else 1f, label = "FloatingKeyAlpha")

        val scope = rememberCoroutineScope()
        val settle: () -> Unit = {
            isDragging = false
            isOnLeft = isNearLeft(spot.value.x, reach.x)
            heightShare = if (reach.y > 0f) spot.value.y / reach.y else START_HEIGHT
            scope.launch {
                spot.animateTo(
                    Offset(if (isOnLeft) 0f else reach.x, spot.value.y),
                    spring(stiffness = Spring.StiffnessMediumLow),
                )
            }
        }
        Box(
            modifier =
                Modifier
                    .offset { spot.value.round() }
                    .size(KeyArea)
                    .graphicsLayer { this.alpha = alpha }
                    // At the edge a drag would otherwise be taken for the system's Back.
                    .systemGestureExclusion()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            touches++
                        }
                    }.pointerInput(reach) {
                        detectDragGestures(
                            onDragStart = { isDragging = true },
                            onDragEnd = settle,
                            onDragCancel = settle,
                        ) { change, by ->
                            change.consume()
                            scope.launch { spot.snapTo((spot.value + by).within(reach)) }
                        }
                    },
            contentAlignment = Alignment.Center,
        ) {
            ToeicIconButton(
                onClick = onClick,
                contentDescription = contentDescription,
                fill = FloatingKeyBrush,
                icon = icon,
            )
        }
    }
}

internal fun isNearLeft(
    x: Float,
    reach: Float,
): Boolean = x < reach / 2

/** The nearest spot that keeps the whole key on the page. */
internal fun Offset.within(reach: Offset) = Offset(x.coerceIn(0f, reach.x), y.coerceIn(0f, reach.y))

@ThemePreviews
@Composable
private fun FloatingKeyPreview() {
    PreviewTheme {
        FloatingKey(onClick = {}, contentDescription = "", modifier = Modifier.height(200.dp)) {
            Icon(painter = painterResource(R.drawable.ic_book_marked), contentDescription = null)
        }
    }
}

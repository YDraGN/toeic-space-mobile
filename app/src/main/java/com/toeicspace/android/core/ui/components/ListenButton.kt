package com.toeicspace.android.core.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.Spacing
import kotlinx.coroutines.delay

/** A tap stays visible this long, also when the sound is late or the phone is muted. */
private const val TAP_FEEDBACK_MILLIS = 900L
private const val BAR_MILLIS = 360
private const val BAR_DELAY_MILLIS = 120
private const val BAR_COUNT = 3
private const val BAR_LOW = 0.3f

/** Bars and the gaps between them share the width: three bars, two gaps of half a bar. */
private const val BAR_UNITS = 4f

/**
 * Square key that plays a sound. From the tap until the sound ends it turns into the brand color
 * with moving bars, so a learner who hears nothing knows the tap worked and checks the volume.
 */
@Composable
fun ListenIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    enabled: Boolean = true,
) {
    val feedback = rememberListenFeedback(isPlaying, onClick)
    val playing = stringResource(R.string.common_label_playing)
    ToeicIconButton(
        onClick = feedback.onClick,
        modifier =
            modifier.semantics(mergeDescendants = true) {
                if (feedback.isActive) stateDescription = playing
            },
        isSelected = feedback.isActive,
        enabled = enabled,
        contentDescription = contentDescription,
    ) {
        SoundIcon(isPlaying = feedback.isActive)
    }
}

/** [ListenIconButton] with a word on it, such as "Nghe". Another [idleIcon] suits a slow replay. */
@Composable
fun ListenButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    compact: Boolean = false,
    dense: Boolean = false,
    idleIcon: Int = R.drawable.ic_volume,
) {
    val feedback = rememberListenFeedback(isPlaying, onClick)
    val playing = stringResource(R.string.common_label_playing)
    SecondaryButton(
        text = text,
        onClick = feedback.onClick,
        modifier =
            modifier.semantics(mergeDescendants = true) {
                if (feedback.isActive) stateDescription = playing
            },
        compact = compact,
        dense = dense,
        isActive = feedback.isActive,
        leadingIcon = { SoundIcon(isPlaying = feedback.isActive, idleIcon = idleIcon) },
    )
}

/** The speaker, or moving bars while the sound plays. */
@Composable
fun SoundIcon(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    idleIcon: Int = R.drawable.ic_volume,
    size: Dp = Dimens.iconSm,
    tint: Color = LocalContentColor.current,
) {
    if (isPlaying) {
        SoundBars(color = tint, modifier = modifier.size(size))
    } else {
        Icon(
            painter = painterResource(idleIcon),
            contentDescription = null,
            tint = tint,
            modifier = modifier.size(size),
        )
    }
}

@Composable
private fun SoundBars(
    color: Color,
    modifier: Modifier,
) {
    val transition = rememberInfiniteTransition(label = "SoundBars")
    val heights =
        List(BAR_COUNT) { index ->
            transition.animateFloat(
                initialValue = BAR_LOW,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        tween(durationMillis = BAR_MILLIS, delayMillis = index * BAR_DELAY_MILLIS),
                        RepeatMode.Reverse,
                    ),
                label = "Bar$index",
            )
        }
    Canvas(modifier = modifier) {
        val bar = size.width / BAR_UNITS
        heights.forEachIndexed { index, height ->
            val barHeight = size.height * height.value
            drawRoundRect(
                color = color,
                topLeft = Offset(index * bar * 1.5f, (size.height - barHeight) / 2),
                size = Size(bar, barHeight),
                cornerRadius = CornerRadius(bar / 2),
            )
        }
    }
}

internal class ListenFeedback(
    val isActive: Boolean,
    val onClick: () -> Unit,
)

/** Keeps a listen control lit from the tap on, and for as long as [isPlaying] says. */
@Composable
internal fun rememberListenFeedback(
    isPlaying: Boolean,
    onClick: () -> Unit,
): ListenFeedback {
    var taps by remember { mutableIntStateOf(0) }
    var justTapped by remember { mutableStateOf(false) }
    LaunchedEffect(taps) {
        if (taps == 0) return@LaunchedEffect
        justTapped = true
        delay(TAP_FEEDBACK_MILLIS)
        justTapped = false
    }
    return ListenFeedback(
        isActive = isPlaying || justTapped,
        onClick = {
            taps++
            onClick()
        },
    )
}

@ThemePreviews
@Composable
private fun ListenButtonPreview() {
    PreviewTheme {
        Row(
            modifier = Modifier.padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            ListenIconButton(onClick = {}, contentDescription = "Nghe")
            ListenIconButton(onClick = {}, contentDescription = "Nghe", isPlaying = true)
            ListenButton(text = "Nghe", onClick = {}, compact = true)
            ListenButton(text = "Nghe", onClick = {}, compact = true, isPlaying = true)
        }
    }
}

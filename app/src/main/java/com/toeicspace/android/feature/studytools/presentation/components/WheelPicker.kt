package com.toeicspace.android.feature.studytools.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.Spacing
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val UNSELECTED_ALPHA = 0.55f
private const val UNSELECTED_SCALE = 0.72f

/** Rows of an endless wheel; far more than anyone scrolls, and the middle is the start. */
private const val ENDLESS_TURNS = 400

private val WheelRowHeight = 50.dp

/** The page or sheet around a wheel stays still however far the wheel is flung. */
private val KeepScroll =
    object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset = available

        override suspend fun onPostFling(
            consumed: Velocity,
            available: Velocity,
        ): Velocity = available
    }

/** The outlined band the chosen values of its [WheelPicker]s sit in. */
@Composable
internal fun WheelFrame(
    modifier: Modifier = Modifier,
    rowHeight: Dp = WheelRowHeight,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.small
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(rowHeight)
                    .background(QuietFill, shape)
                    .border(Dimens.strokeThin, AccentBlue, shape),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * A column of values that turns like a wheel and stops on one: [selected] is the index of the one
 * in the middle, of [count]. A screen reader sees one adjustable control called [label].
 */
@Composable
internal fun WheelPicker(
    count: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    label: String,
    text: (Int) -> String,
    modifier: Modifier = Modifier,
    isEndless: Boolean = true,
    rowHeight: Dp = WheelRowHeight,
    textStyle: TextStyle = MaterialTheme.typography.displayLarge,
) {
    val firstRow = if (isEndless) count * (ENDLESS_TURNS / 2) else 0
    val state = rememberLazyListState(initialFirstVisibleItemIndex = firstRow + selected)
    val rowHeightPx = with(LocalDensity.current) { rowHeight.toPx() }
    val middle by remember(state, rowHeightPx) {
        derivedStateOf { state.middleRow(rowHeightPx) }
    }
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)
    LaunchedEffect(state, count) {
        snapshotFlow { middle % count }.collect { if (it != currentSelected) currentOnSelect(it) }
    }
    // Chosen elsewhere, such as by a preset: jump there, as passing values must not be reported.
    LaunchedEffect(selected, count) {
        if (middle % count != selected && !state.isScrollInProgress) {
            state.scrollToItem(middle - middle % count + selected)
        }
    }
    val scope = rememberCoroutineScope()
    LazyColumn(
        state = state,
        flingBehavior = rememberSnapFlingBehavior(state),
        contentPadding = PaddingValues(vertical = rowHeight),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            modifier
                .height(rowHeight * 3)
                .nestedScroll(KeepScroll)
                .clearAndSetSemantics {
                    contentDescription = label
                    stateDescription = text(selected)
                    progressBarRangeInfo =
                        ProgressBarRangeInfo(
                            current = selected.toFloat(),
                            range = 0f..(count - 1).toFloat(),
                            steps = (count - 2).coerceAtLeast(0),
                        )
                    setProgress { target ->
                        val value = target.roundToInt().coerceIn(0, count - 1)
                        val isNew = value != selected
                        if (isNew) onSelect(value)
                        isNew
                    }
                },
    ) {
        items(if (isEndless) count * ENDLESS_TURNS else count) { row ->
            val isMiddle = row == middle
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(rowHeight)
                        .selectable(
                            selected = isMiddle,
                            interactionSource = null,
                            indication = null,
                            onClick = { scope.launch { state.animateScrollToItem(row) } },
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = text(row % count),
                    style = textStyle,
                    color = OceanicInk,
                    maxLines = 1,
                    softWrap = false,
                    modifier =
                        Modifier.graphicsLayer {
                            alpha = if (isMiddle) 1f else UNSELECTED_ALPHA
                            scaleX = if (isMiddle) 1f else UNSELECTED_SCALE
                            scaleY = scaleX
                        },
                )
            }
        }
    }
}

private fun LazyListState.middleRow(rowHeightPx: Float): Int =
    if (firstVisibleItemScrollOffset > rowHeightPx / 2) {
        firstVisibleItemIndex + 1
    } else {
        firstVisibleItemIndex
    }

/** The colon between two wheels. */
@Composable
internal fun WheelColon(modifier: Modifier = Modifier) {
    Text(
        text = ":",
        style = MaterialTheme.typography.displayLarge,
        color = OceanicInk,
        modifier = modifier.clearAndSetSemantics {},
    )
}

internal fun twoDigits(value: Int): String = value.toString().padStart(2, '0')

@ThemePreviews
@Composable
private fun WheelPickerPreview() {
    PreviewTheme {
        WheelFrame(modifier = Modifier.padding(Spacing.md)) {
            WheelPicker(24, 20, {}, "Giờ", ::twoDigits, Modifier.weight(1f))
            WheelColon()
            WheelPicker(60, 0, {}, "Phút", ::twoDigits, Modifier.weight(1f))
        }
    }
}

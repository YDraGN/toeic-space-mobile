package com.toeicspace.android.feature.studytools.presentation.timer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SheetButtons
import com.toeicspace.android.core.ui.components.SheetPage
import com.toeicspace.android.core.ui.components.SheetTitle
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToeicSheet
import com.toeicspace.android.core.ui.components.gameKey
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.BrandDiagonalBrush
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.studytools.domain.StudyTimer
import com.toeicspace.android.feature.studytools.domain.TimerPhase
import com.toeicspace.android.feature.studytools.presentation.components.rememberTimeLeft
import com.toeicspace.android.feature.studytools.presentation.countdownText
import com.toeicspace.android.feature.studytools.presentation.timerEndBody
import com.toeicspace.android.feature.studytools.presentation.timerEndTitle
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.minutes

private val MiniClockEnd = 14.dp

/** Clear of a page's bottom buttons. */
private val MiniClockBottom = 104.dp
private val MiniIconSize = 38.dp
private val DoneCardWidth = 480.dp

/**
 * The time left, floating over the lesson. It can be dragged off whatever it covers, and opens the
 * timer. It fills its parent only to know how far it can go; touches beside it pass through.
 */
@Composable
internal fun MiniTimer(
    timer: StudyTimer,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragX by rememberSaveable { mutableFloatStateOf(0f) }
    var dragY by rememberSaveable { mutableFloatStateOf(0f) }
    var area by remember { mutableStateOf(IntSize.Zero) }
    var clock by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val end = with(density) { MiniClockEnd.toPx() }
    val bottom = with(density) { MiniClockBottom.toPx() }

    // Kept inside after a rotation and above the keyboard too, so read each time it is placed.
    fun offsetX() = dragX.coerceIn(minOf(0f, end + clock.width - area.width), end)

    fun offsetY() = dragY.coerceIn(minOf(0f, bottom + clock.height - area.height), bottom)

    Box(modifier = modifier.fillMaxSize().safeDrawingPadding().onSizeChanged { area = it }) {
        MiniClockFace(
            timer = timer,
            onClick = onClick,
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = MiniClockEnd, bottom = MiniClockBottom)
                    .offset { IntOffset(offsetX().roundToInt(), offsetY().roundToInt()) }
                    .onSizeChanged { clock = it }
                    .pointerInput(Unit) {
                        detectDragGestures { change, amount ->
                            change.consume()
                            dragX = offsetX() + amount.x
                            dragY = offsetY() + amount.y
                        }
                    },
        )
    }
}

@Composable
private fun MiniClockFace(
    timer: StudyTimer,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val left = countdownText(rememberTimeLeft(timer))
    val description = stringResource(R.string.timer_cd_mini, left)
    val isPaused = timer.phase == TimerPhase.PAUSED
    Row(
        modifier =
            modifier
                .gameKey(
                    onClick = onClick,
                    shape = PillShape,
                    background = SolidColor(CardSurface),
                    borderColor = CardBorder,
                    lipColor = LocalToeicColors.current.line,
                ).semantics { contentDescription = description }
                .padding(
                    start = Spacing.sm,
                    end = Spacing.md,
                    top = Spacing.space6,
                    bottom = Spacing.space6,
                ),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(MiniIconSize)
                    .background(BrandDiagonalBrush, CircleShape)
                    .border(Dimens.strokeThin, CardBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter =
                    painterResource(
                        if (isPaused) R.drawable.ic_pause else R.drawable.ic_timer,
                    ),
                contentDescription = null,
                tint = OnHero,
                modifier = Modifier.size(Dimens.iconSm),
            )
        }
        Text(
            text = left,
            style = MaterialTheme.typography.headlineSmall,
            color = OceanicInk,
            maxLines = 1,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

/** "Hết 25 phút rồi!": a sheet on phones, a card in the middle of a tablet. */
@Composable
internal fun TimerDone(
    timer: StudyTimer,
    onDone: () -> Unit,
    onStudyMore: () -> Unit,
    onTakeBreak: () -> Unit,
) {
    val content: @Composable ColumnScope.() -> Unit = {
        DoneContent(
            timer = timer,
            onDone = onDone,
            onStudyMore = onStudyMore,
            onTakeBreak = onTakeBreak,
        )
    }
    if (currentWindowWidth().isAtLeastMedium) {
        Dialog(onDismissRequest = onDone) {
            val shape = MaterialTheme.shapes.extraLarge
            Column(
                modifier =
                    Modifier
                        .widthIn(max = DoneCardWidth)
                        .background(CardSurface, shape)
                        .border(Dimens.strokeThin, CardBorder, shape)
                        .verticalScroll(rememberScrollState())
                        .padding(Spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.smd),
            ) {
                MascotView(
                    mascotResId = timer.doneMascot,
                    size = Dimens.mascotMd,
                    isFloating = false,
                )
                content()
            }
        }
    } else {
        ToeicSheet(onDismiss = onDone, mascotResId = timer.doneMascot, content = content)
    }
}

private val StudyTimer.doneMascot: Int
    get() = if (isBreak) R.drawable.oy2_determined else R.drawable.oy2_cheer

@Composable
private fun DoneContent(
    timer: StudyTimer,
    onDone: () -> Unit,
    onStudyMore: () -> Unit,
    onTakeBreak: () -> Unit,
) {
    val resources = LocalResources.current
    SheetTitle(text = timerEndTitle(resources, timer), textAlign = TextAlign.Center)
    Text(
        text = timerEndBody(resources, timer),
        style = MaterialTheme.typography.bodyMedium,
        color = InkSoft,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    PrimaryButton(
        text =
            stringResource(
                if (timer.hasAlert) R.string.timer_action_silence else R.string.timer_action_done,
            ),
        onClick = onDone,
        leadingIcon = {
            Icon(
                painter =
                    painterResource(
                        if (timer.hasAlert) R.drawable.ic_bell else R.drawable.ic_check,
                    ),
                contentDescription = null,
                modifier = Modifier.size(Dimens.iconSm),
            )
        },
        modifier = Modifier.fillMaxWidth(),
    )
    SheetButtons { modifier ->
        SecondaryButton(
            text = stringResource(R.string.timer_action_study_more),
            onClick = onStudyMore,
            compact = true,
            modifier = modifier,
        )
        if (!timer.isBreak) {
            SecondaryButton(
                text = stringResource(R.string.timer_action_break),
                onClick = onTakeBreak,
                compact = true,
                modifier = modifier,
            )
        }
    }
}

private val PreviewDone =
    StudyTimer(
        phase = TimerPhase.FINISHED,
        totalMillis = 25.minutes.inWholeMilliseconds,
        startedAt = 1_798_288_320_000,
        endsAt = 1_798_289_820_000,
        endsAtElapsed = 0,
        bootCount = 0,
    )

@ThemePreviews
@Composable
private fun TimerDonePreview() {
    PreviewTheme {
        SheetPage(mascotResId = R.drawable.oy2_cheer) {
            DoneContent(timer = PreviewDone, onDone = {}, onStudyMore = {}, onTakeBreak = {})
        }
    }
}

@ThemePreviews
@Composable
private fun MiniTimerPreview() {
    PreviewTheme {
        MiniClockFace(
            timer =
                PreviewDone.copy(
                    phase = TimerPhase.PAUSED,
                    pausedLeftMillis = 18.minutes.inWholeMilliseconds,
                ),
            onClick = {},
            modifier = Modifier.padding(Spacing.md),
        )
    }
}

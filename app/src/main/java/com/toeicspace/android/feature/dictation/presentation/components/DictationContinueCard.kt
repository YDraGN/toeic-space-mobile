package com.toeicspace.android.feature.dictation.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ScenePicture
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToeicProgressBar
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LightToeicColors
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceShapes
import com.toeicspace.android.core.ui.theme.hardShadow
import com.toeicspace.android.feature.dictation.domain.DictationContinue

private val CardMinHeight = 212.dp
private val DoneNodeSize = 54.dp
private val CurrentNodeSize = 74.dp
private val PathMascotSize = 72.dp
private val PlayIconSize = 18.dp

/** Share of the card the panel takes; the rest shows the path with the learner's stage. */
private const val PANEL_WEIGHT = 1.15f

/** Back to the stage the learner is on: a panel with the progress over a piece of the map. */
@Composable
internal fun DictationContinueCard(
    dictation: DictationContinue,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = ToeicSpaceShapes.medium
    Surface(
        modifier = modifier.fillMaxWidth().hardShadow(shape),
        shape = shape,
        border = BorderStroke(Dimens.strokeThin, CardBorder),
    ) {
        Box {
            // Behind the row and as tall as it: large text makes the panel grow.
            ScenePicture(
                pictureRes = R.drawable.img_dictation_path,
                alignment = Alignment.Center,
                modifier = Modifier.matchParentSize(),
            )
            Row(
                modifier =
                    Modifier
                        .heightIn(min = CardMinHeight)
                        .height(IntrinsicSize.Min)
                        .padding(Spacing.smd),
            ) {
                ProgressPanel(
                    dictation = dictation,
                    onPlayClick = onPlayClick,
                    modifier = Modifier.weight(PANEL_WEIGHT).fillMaxHeight(),
                )
                StageOnPath(
                    stage = dictation.stage,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun ProgressPanel(
    dictation: DictationContinue,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalToeicColors.current
    val shape = ToeicSpaceShapes.small
    Column(
        modifier =
            modifier
                .background(colors.card, shape)
                .border(Dimens.strokeThin, colors.line, shape)
                .padding(Spacing.smd),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(
            text =
                stringResource(
                    R.string.dictation_label_continue_stage,
                    dictation.level,
                    dictation.stage,
                ),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = colors.accent,
        )
        Text(
            text = stringResource(R.string.game_title_dictation),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.ink,
        )
        val passed =
            stringResource(
                R.string.dictation_label_sentences_passed,
                dictation.passed,
                dictation.total,
            )
        Text(text = passed, style = MaterialTheme.typography.labelMedium, color = colors.inkSoft)
        ToeicProgressBar(
            progress = dictation.passed.toFloat() / dictation.total.coerceAtLeast(1),
            modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.xs),
        )
        PrimaryButton(
            text = stringResource(R.string.home_action_play_dictation),
            onClick = onPlayClick,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_play),
                    contentDescription = null,
                    modifier = Modifier.size(PlayIconSize),
                )
            },
        )
    }
}

/** The stage behind the learner and the one they are on, with Oysteic beside it. */
@Composable
private fun StageOnPath(
    stage: Int,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        if (stage > 1) {
            Image(
                painter = painterResource(R.drawable.img_stage_done),
                contentDescription = null,
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = Spacing.md)
                        .size(DoneNodeSize),
            )
        }
        Box(
            modifier = Modifier.align(Alignment.BottomStart).size(CurrentNodeSize),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.img_stage_current),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
            )
            // The node is gold in both themes, so its number stays dark.
            Text(
                text = stage.toString(),
                style = MaterialTheme.typography.headlineSmall,
                color = LightToeicColors.ink,
                modifier = Modifier.padding(bottom = Spacing.sm),
            )
        }
        MascotView(
            mascotResId = R.drawable.oy2_listening,
            size = PathMascotSize,
            isFloating = false,
            modifier = Modifier.align(Alignment.BottomEnd),
        )
    }
}

@ThemePreviews
@Composable
private fun DictationContinueCardPreview() {
    PreviewTheme {
        DictationContinueCard(
            dictation =
                DictationContinue(
                    level = 1,
                    stage = 4,
                    courseId = 4,
                    title = "Mệt, chán và lo lắng",
                    passed = 6,
                    total = 28,
                ),
            onPlayClick = {},
            modifier = Modifier.padding(Spacing.md),
        )
    }
}

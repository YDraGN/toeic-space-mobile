package com.toeicspace.android.feature.exam.presentation.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CoralBadge
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HintText
import com.toeicspace.android.core.ui.theme.JournalPaper
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.SeaDeep
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SubtleBorder
import com.toeicspace.android.feature.exam.domain.AnswerOption
import com.toeicspace.android.feature.exam.domain.GroupQuestion
import com.toeicspace.android.feature.exam.domain.QuestionGroup
import com.toeicspace.android.feature.exam.domain.QuestionMark
import com.toeicspace.android.feature.exam.domain.QuestionReveal
import com.toeicspace.android.feature.exam.domain.formatClock
import com.toeicspace.android.feature.exam.domain.markOf
import com.toeicspace.android.feature.exam.domain.splitTranslation
import com.toeicspace.android.feature.exam.presentation.components.ExamPaper
import com.toeicspace.android.feature.exam.presentation.components.PaperPadding
import com.toeicspace.android.feature.exam.presentation.components.PartLabel
import com.toeicspace.android.feature.exam.presentation.components.PixelShape
import com.toeicspace.android.feature.exam.presentation.components.examHeadingStyle
import com.toeicspace.android.feature.exam.presentation.components.plainText
import com.toeicspace.android.feature.exam.presentation.components.richText

private val BubbleSize = 32.dp
private val CellSize = 40.dp
private val ImageMaxHeight = 420.dp

/** One screen of the paper: shared audio, images and passage, then its questions. */
@Composable
internal fun GroupSheet(
    group: QuestionGroup,
    audio: AudioState,
    canAnswer: Boolean,
    isReview: Boolean,
    onAnswer: (questionId: String, option: AnswerOption) -> Unit,
    onFlag: (questionId: String) -> Unit,
    audioControls: AudioControls,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            PartLabel(part = group.part)
            Text(
                text =
                    if (group.firstNumber == group.lastNumber) {
                        stringResource(R.string.exam_label_question_number, group.firstNumber)
                    } else {
                        stringResource(
                            R.string.exam_label_question_range,
                            group.firstNumber,
                            group.lastNumber,
                        )
                    },
                style = MaterialTheme.typography.labelLarge,
                color = HintText,
            )
        }
        if (group.isListening && group.audioUrl != null) AudioBar(audio, audioControls)
        group.imageUrls.forEach { url -> PaperImage(url) }
        if (group.content != null ||
            group.title.isNotEmpty()
        ) {
            PassageSheet(group, showTranslation = isReview)
        }
        ExamPaper(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = PaperPadding.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            ) {
                group.questions.forEach { question ->
                    QuestionBlock(
                        question = question,
                        canAnswer = canAnswer && !question.checked && question.reveal == null,
                        showFlag = !isReview,
                        onAnswer = { onAnswer(question.id, it) },
                        onFlag = { onFlag(question.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PaperImage(url: String) {
    AsyncImage(
        model = url,
        contentDescription = stringResource(R.string.exam_cd_question_image),
        contentScale = ContentScale.Fit,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(max = ImageMaxHeight)
                .background(Color.White, MaterialTheme.shapes.small)
                .border(Dimens.borderHairline, CardBorder, MaterialTheme.shapes.small)
                .padding(Spacing.xs),
    )
}

/** Passage title and text on plain journal paper (long texts read better without rules). */
@Composable
private fun PassageSheet(
    group: QuestionGroup,
    showTranslation: Boolean,
) {
    var translationOpen by rememberSaveable(group.id) { mutableStateOf(false) }
    ExamPaper(modifier = Modifier.fillMaxWidth(), ruled = false) {
        Column(
            modifier = PaperPadding.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            if (group.title.isNotEmpty()) {
                Text(
                    text = group.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = HintText,
                )
            }
            group.content?.let {
                Text(text = richText(it), style = AppTextStyles.ReadingBody, color = OceanicInk)
            }
            if (showTranslation && group.translation != null) {
                TextButton(onClick = { translationOpen = !translationOpen }) {
                    Text(
                        stringResource(
                            if (translationOpen) {
                                R.string.exam_action_hide_translation
                            } else {
                                R.string.exam_action_show_translation
                            },
                        ),
                    )
                }
                if (translationOpen) {
                    Text(
                        text = richText(group.translation),
                        style = AppTextStyles.ReadingBody,
                        color = HintText,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuestionBlock(
    question: GroupQuestion,
    canAnswer: Boolean,
    showFlag: Boolean,
    onAnswer: (AnswerOption) -> Unit,
    onFlag: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                text = "${question.number}.",
                style = examHeadingStyle(),
            )
            Text(
                text =
                    if (question.text.isNotEmpty()) {
                        richText(
                            question.text,
                        )
                    } else {
                        richText(stringResource(R.string.exam_label_listen_choose))
                    },
                style = MaterialTheme.typography.bodyLarge,
                color = if (question.text.isNotEmpty()) OceanicInk else HintText,
                modifier = Modifier.weight(1f).padding(top = Spacing.xs),
            )
            if (showFlag) {
                IconButton(onClick = onFlag) {
                    Icon(
                        painter = painterResource(R.drawable.ic_flag),
                        contentDescription =
                            stringResource(
                                if (question.flagged) {
                                    R.string.exam_cd_unflag
                                } else {
                                    R.string.exam_cd_flag
                                },
                            ),
                        tint = if (question.flagged) CoralBadge else HintText,
                    )
                }
            }
        }
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            question.options.forEach { (key, text) ->
                OptionRow(
                    key = key,
                    text = text,
                    state = optionState(question, key),
                    enabled = canAnswer,
                    onClick = { onAnswer(key) },
                )
            }
        }
        question.reveal?.let { reveal -> RevealBox(reveal) }
    }
}

private enum class OptionState { IDLE, SELECTED, CORRECT, WRONG }

private fun optionState(
    question: GroupQuestion,
    key: AnswerOption,
): OptionState {
    val reveal = question.reveal
    val chosen = reveal?.userAnswer ?: question.userAnswer
    return when {
        reveal != null && reveal.correctAnswer == key -> OptionState.CORRECT
        reveal != null && chosen == key -> OptionState.WRONG
        chosen == key -> OptionState.SELECTED
        else -> OptionState.IDLE
    }
}

@Composable
private fun OptionRow(
    key: AnswerOption,
    text: String,
    state: OptionState,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val (container, content, border) =
        when (state) {
            OptionState.IDLE -> Triple(Color.Transparent, OceanicInk, SubtleBorder)
            OptionState.SELECTED -> Triple(SkyTone.container, SeaDeep, SeaDeep)
            OptionState.CORRECT -> Triple(MintTone.container, MintTone.content, MintTone.content)
            OptionState.WRONG -> Triple(BlushTone.container, BlushTone.content, BlushTone.content)
        }
    val label = plainText(text)
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = container,
        border = BorderStroke(Dimens.borderHairline, border),
        modifier =
            Modifier
                .fillMaxWidth()
                .selectable(
                    selected = state == OptionState.SELECTED,
                    enabled = enabled,
                    role = Role.RadioButton,
                    onClick = onClick,
                ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(BubbleSize)
                        .background(
                            if (state ==
                                OptionState.IDLE
                            ) {
                                Color.White
                            } else {
                                content
                            },
                            CircleShape,
                        ).border(Dimens.borderHairline, border, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = key.name,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (state == OptionState.IDLE) OceanicInk else Color.White,
                )
            }
            Text(
                text = label.ifEmpty { stringResource(R.string.exam_label_option_audio) },
                style = MaterialTheme.typography.bodyMedium,
                color = if (label.isEmpty()) HintText else content,
                modifier = Modifier.weight(1f).padding(vertical = Spacing.xs),
            )
            when (state) {
                OptionState.CORRECT ->
                    Icon(
                        painterResource(R.drawable.ic_check),
                        null,
                        tint = content,
                    )
                OptionState.WRONG -> Icon(painterResource(R.drawable.ic_x), null, tint = content)
                else -> Unit
            }
        }
    }
}

@Composable
private fun RevealBox(reveal: QuestionReveal) {
    val tone =
        when (reveal.isCorrect) {
            true -> MintTone
            false -> BlushTone
            null -> PeachTone
        }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(tone.container.copy(alpha = 0.5f), MaterialTheme.shapes.extraSmall)
                .padding(Spacing.smd),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(
            text =
                when (reveal.isCorrect) {
                    true -> stringResource(R.string.exam_reveal_correct)
                    false -> stringResource(R.string.exam_reveal_wrong, reveal.correctAnswer.name)
                    null -> stringResource(R.string.exam_reveal_skipped, reveal.correctAnswer.name)
                },
            style = MaterialTheme.typography.titleSmall,
            color = tone.content,
        )
        reveal.transcript?.let { transcript ->
            val (script, translation) = splitTranscript(transcript)
            Text(
                stringResource(R.string.exam_label_transcript),
                style = MaterialTheme.typography.labelLarge,
                color = LilacTone.content,
            )
            script?.let {
                Text(
                    richText(it),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OceanicInk,
                )
            }
            translation?.let {
                Text(richText(it), style = MaterialTheme.typography.bodyMedium, color = HintText)
            }
        }
        reveal.explanation?.takeIf { it.isNotBlank() }?.let {
            Text(
                stringResource(R.string.exam_label_explanation),
                style = MaterialTheme.typography.labelLarge,
                color = LilacTone.content,
            )
            Text(richText(it), style = MaterialTheme.typography.bodyMedium, color = OceanicInk)
        }
    }
}

/** A listening transcript is "script<hr/>translation". */
private fun splitTranscript(value: String): Pair<String?, String?> {
    val parts = value.split(Regex("<hr\\s*/?>", RegexOption.IGNORE_CASE))
    val script = parts.first().trim().ifEmpty { null }
    val translation =
        parts
            .drop(1)
            .joinToString(" ")
            .trim()
            .ifEmpty { null }
    return if (translation == null) splitTranslation(script) else script to translation
}

data class AudioControls(
    val onTogglePlay: () -> Unit = {},
    val onSeekBy: (Long) -> Unit = {},
    val onSeekTo: (Long) -> Unit = {},
    val onSpeed: (Float) -> Unit = {},
)

private val Speeds = listOf(0.75f, 1f, 1.25f)
private const val SEEK_STEP_MS = 5_000L
private const val MILLIS_PER_SECOND = 1_000L

@Composable
internal fun AudioBar(
    audio: AudioState,
    controls: AudioControls,
) {
    val playLabel =
        stringResource(if (audio.isPlaying) R.string.exam_cd_pause else R.string.exam_cd_play)
    Surface(
        shape = MaterialTheme.shapes.small,
        color = JournalPaper,
        border = BorderStroke(Dimens.borderHairline, SkyTone.content.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = controls.onTogglePlay,
                    modifier =
                        Modifier.semantics {
                            contentDescription =
                                playLabel
                        },
                ) {
                    Icon(
                        painter =
                            painterResource(
                                if (audio.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
                            ),
                        contentDescription = null,
                        tint = SeaDeep,
                    )
                }
                IconButton(onClick = { controls.onSeekBy(-SEEK_STEP_MS) }) {
                    Icon(
                        painterResource(R.drawable.ic_rotate_ccw),
                        stringResource(R.string.exam_cd_back_5),
                        tint = SeaDeep,
                    )
                }
                Slider(
                    value =
                        if (audio.durationMs >
                            0
                        ) {
                            audio.positionMs.toFloat() / audio.durationMs
                        } else {
                            0f
                        },
                    onValueChange = { fraction ->
                        controls.onSeekTo((fraction * audio.durationMs).toLong())
                    },
                    enabled = audio.durationMs > 0,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text =
                        formatClock(audio.positionMs / MILLIS_PER_SECOND) + " / " +
                            formatClock(audio.durationMs / MILLIS_PER_SECOND),
                    style = AppTextStyles.Caption,
                    color = HintText,
                    modifier = Modifier.padding(start = Spacing.xs),
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(R.drawable.ic_volume),
                    null,
                    tint = HintText,
                    modifier = Modifier.size(Dimens.iconSm),
                )
                Speeds.forEach { speed ->
                    val selected = audio.speed == speed
                    Text(
                        text = "${speed}x",
                        style = AppTextStyles.Caption,
                        color = if (selected) Color.White else SeaDeep,
                        modifier =
                            Modifier
                                .background(if (selected) SeaDeep else QuietFill, PixelShape)
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = { controls.onSpeed(speed) },
                                ).padding(horizontal = Spacing.sm, vertical = 2.dp),
                    )
                }
                if (audio.hasError) {
                    Text(
                        stringResource(R.string.exam_error_audio),
                        style = AppTextStyles.Caption,
                        color = BlushTone.content,
                    )
                }
            }
        }
    }
}

/** The question grid: tap a number to jump to its group. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuestionNavigator(
    groups: List<QuestionGroup>,
    currentIndex: Int,
    onQuestionClick: (questionId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        groups.groupBy { it.part }.forEach { (part, partGroups) ->
            PartLabel(part = part)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                partGroups.forEach { group ->
                    val isCurrent = groups.indexOf(group) == currentIndex
                    group.questions.forEach { q ->
                        NavigatorCell(
                            number = q.number,
                            mark = markOf(q, isCurrent),
                            onClick = { onQuestionClick(q.id) },
                        )
                    }
                }
            }
        }
        NavigatorLegend()
    }
}

@Composable
private fun NavigatorCell(
    number: Int,
    mark: QuestionMark,
    onClick: () -> Unit,
) {
    val (container, content) = markColors(mark)
    val markLabel = stringResource(markLabelRes(mark))
    Box(
        modifier =
            Modifier
                .size(CellSize)
                .background(container, PixelShape)
                .border(
                    width =
                        if (mark ==
                            QuestionMark.CURRENT
                        ) {
                            Dimens.strokeThin
                        } else {
                            Dimens.borderHairline
                        },
                    color = if (mark == QuestionMark.CURRENT) SeaDeep else SubtleBorder,
                    shape = PixelShape,
                ).selectable(
                    selected = mark == QuestionMark.CURRENT,
                    role = Role.Button,
                    onClick = onClick,
                ).semantics { contentDescription = "$number, $markLabel" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = number.toString(),
            style = AppTextStyles.Caption.copy(fontWeight = FontWeight.Bold),
            color = content,
        )
    }
}

private fun markColors(mark: QuestionMark): Pair<Color, Color> =
    when (mark) {
        QuestionMark.CURRENT -> Color.White to SeaDeep
        QuestionMark.ANSWERED -> SkyTone.container to SeaDeep
        QuestionMark.FLAGGED -> PeachTone.container to PeachTone.content
        QuestionMark.UNANSWERED -> Color.White to HintText
        QuestionMark.CORRECT -> MintTone.container to MintTone.content
        QuestionMark.WRONG -> BlushTone.container to BlushTone.content
        QuestionMark.SKIPPED -> QuietFill to HintText
    }

private fun markLabelRes(mark: QuestionMark): Int =
    when (mark) {
        QuestionMark.CURRENT -> R.string.exam_mark_current
        QuestionMark.ANSWERED -> R.string.exam_mark_answered
        QuestionMark.FLAGGED -> R.string.exam_mark_flagged
        QuestionMark.UNANSWERED -> R.string.exam_mark_unanswered
        QuestionMark.CORRECT -> R.string.exam_mark_correct
        QuestionMark.WRONG -> R.string.exam_mark_wrong
        QuestionMark.SKIPPED -> R.string.exam_mark_skipped
    }

private val LegendMarks =
    listOf(QuestionMark.ANSWERED, QuestionMark.FLAGGED, QuestionMark.UNANSWERED)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NavigatorLegend() {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        LegendMarks.forEach { mark ->
            val (container, _) = markColors(mark)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Box(
                    Modifier
                        .size(
                            12.dp,
                        ).background(
                            container,
                            PixelShape,
                        ).border(Dimens.borderHairline, SubtleBorder, PixelShape),
                )
                Text(
                    stringResource(markLabelRes(mark)),
                    style = AppTextStyles.Caption,
                    color = HintText,
                )
            }
        }
    }
}

@Composable
internal fun rememberAudioControls(audio: ExamAudio): AudioControls =
    remember(audio) {
        AudioControls(
            onTogglePlay = audio::togglePlay,
            onSeekBy = audio::seekBy,
            onSeekTo = audio::seekTo,
            onSpeed = audio::setSpeed,
        )
    }

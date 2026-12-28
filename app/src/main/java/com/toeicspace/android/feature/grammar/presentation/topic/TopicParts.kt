package com.toeicspace.android.feature.grammar.presentation.topic

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.MascotTip
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicSectionHeader
import com.toeicspace.android.core.ui.components.ToneLabel
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.grammar.domain.GrammarBlock
import com.toeicspace.android.feature.grammar.domain.GrammarWord
import com.toeicspace.android.feature.grammar.domain.KnowledgeExample
import com.toeicspace.android.feature.grammar.domain.KnowledgeTrap
import com.toeicspace.android.feature.grammar.domain.KnowledgeUnit
import com.toeicspace.android.feature.grammar.domain.LessonProgress
import com.toeicspace.android.feature.grammar.domain.UnitScore
import com.toeicspace.android.feature.grammar.presentation.components.starsFor
import com.toeicspace.android.feature.vocabulary.domain.LookedUpWord
import com.toeicspace.android.feature.vocabulary.domain.PartOfSpeech
import com.toeicspace.android.feature.vocabulary.presentation.components.labelRes
import com.toeicspace.android.feature.vocabulary.presentation.save.SaveWordButton
import com.toeicspace.android.feature.vocabulary.presentation.save.SaveWordFailedNote

/** One card of the lesson. */
@Composable
internal fun LessonPage(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    ToeicCard(modifier = modifier.fillMaxWidth(), itemSpacing = Spacing.smd, content = content)
}

@Composable
internal fun BulletList(
    items: List<String>,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        items.forEach { item ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = "•",
                    style = AppTextStyles.ReadingBody,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Text(text = item, style = AppTextStyles.ReadingBody, color = color)
            }
        }
    }
}

@Composable
internal fun GoalsPage(
    title: String,
    goals: List<String>,
) {
    LessonPage {
        ToeicSectionHeader(title = title, iconRes = R.drawable.ic_target, tone = LilacTone)
        if (goals.isNotEmpty()) {
            Text(
                text = stringResource(R.string.grammar_label_goals),
                style = AppTextStyles.SectionTitle,
                color = MaterialTheme.colorScheme.secondary,
            )
            BulletList(goals)
        }
    }
}

/** A knowledge unit on its own card; its sub-units follow inside it, a step in. */
@Composable
internal fun UnitPage(unit: KnowledgeUnit) {
    LessonPage {
        UnitBody(unit = unit, isSubUnit = false)
        unit.subItems.forEach { sub ->
            Column(
                modifier = Modifier.padding(top = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.smd),
            ) {
                UnitBody(unit = sub, isSubUnit = true)
            }
        }
    }
}

@Composable
private fun UnitBody(
    unit: KnowledgeUnit,
    isSubUnit: Boolean,
) {
    Text(
        text = unit.code,
        style = AppTextStyles.KickerLabel,
        color = MaterialTheme.colorScheme.secondary,
    )
    Text(
        text = unit.title,
        style = if (isSubUnit) AppTextStyles.SectionTitle else MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
    if (unit.mainIdea.isNotBlank()) {
        Text(
            text = unit.mainIdea,
            style = AppTextStyles.ReadingBody,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
    if (unit.signals.isNotEmpty()) {
        SectionLabel(R.string.grammar_label_signals)
        BulletList(unit.signals)
    }
    unit.formula?.let { formula ->
        SectionLabel(R.string.grammar_label_formula)
        Surface(
            shape = MaterialTheme.shapes.extraSmall,
            color = SkyTone.container,
            border = BorderStroke(Dimens.borderHairline, SkyTone.content),
        ) {
            Text(
                text = formula,
                style = AppTextStyles.SectionTitle,
                color = SkyTone.content,
                modifier = Modifier.padding(horizontal = Spacing.smd, vertical = Spacing.sm),
            )
        }
    }
    unit.diagram?.let { DiagramCard(it) }
    if (unit.examples.isNotEmpty()) {
        SectionLabel(R.string.grammar_label_examples)
        unit.examples.forEach { ExampleLine(it) }
    }
    if (unit.traps.isNotEmpty()) {
        SectionLabel(R.string.grammar_label_traps)
        unit.traps.forEach { TrapCard(it) }
    }
    unit.tip?.let { MascotTip(text = stringResource(R.string.grammar_label_tip_text, it)) }
    unit.recall?.let { recall ->
        ToneLabel(
            text = stringResource(R.string.grammar_label_recall, recall.codes.joinToString(", ")),
            tone = LilacTone,
        )
        Text(
            text = recall.note,
            style = AppTextStyles.Caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SectionLabel(res: Int) {
    Text(
        text = stringResource(res),
        style = AppTextStyles.KickerLabel,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** [label] highlighted inside [sentence], the way the web marks the phrase taught. */
internal fun highlighted(
    sentence: String,
    label: String,
    tone: TagTone,
): AnnotatedString =
    buildAnnotatedString {
        val start = if (label.isBlank()) -1 else sentence.indexOf(label, ignoreCase = true)
        if (start < 0) {
            append(sentence)
            return@buildAnnotatedString
        }
        append(sentence.substring(0, start))
        withStyle(
            SpanStyle(
                background = tone.container,
                color = tone.content,
                fontWeight = FontWeight.Bold,
            ),
        ) {
            append(sentence.substring(start, start + label.length))
        }
        append(sentence.substring(start + label.length))
    }

@Composable
private fun ExampleLine(example: KnowledgeExample) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            text = highlighted(example.sentence, example.label, PeachTone),
            style = AppTextStyles.ReadingBody,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = example.translation,
            style = AppTextStyles.TranslationSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        example.caption?.takeIf { it.isNotBlank() }?.let {
            Text(
                text = it,
                style = AppTextStyles.HelperText,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TrapCard(trap: KnowledgeTrap) {
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = BlushTone.container,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.smd),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            trap.part?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = stringResource(R.string.grammar_label_trap_part, it),
                    style = AppTextStyles.KickerLabel,
                    color = BlushTone.content,
                )
            }
            Text(text = trap.trap, style = AppTextStyles.ListItemTitle, color = BlushTone.content)
            Text(
                text = stringResource(R.string.grammar_label_trap_why, trap.why),
                style = AppTextStyles.ReadingBody,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.grammar_label_trap_avoid, trap.avoid),
                style = AppTextStyles.ReadingBody,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
internal fun SummaryPage(summary: List<String>) {
    LessonPage {
        ToeicSectionHeader(
            title = stringResource(R.string.grammar_label_summary),
            iconRes = R.drawable.ic_notepad,
            tone = MintTone,
        )
        BulletList(summary)
    }
}

private fun GrammarWord.toLookedUp(partOfSpeech: PartOfSpeech) =
    LookedUpWord(
        word = word,
        phonetic = ipa.ifBlank { null },
        meaningVi = meaning,
        example = example,
        exampleVi = exampleTranslation,
        partOfSpeech = partOfSpeech,
    )

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WordCard(
    word: GrammarWord,
    partOfSpeech: PartOfSpeech,
    isSignedIn: Boolean,
    known: Boolean,
    onToggleKnown: () -> Unit,
) {
    ToeicCard(
        modifier = Modifier.fillMaxWidth(),
        itemSpacing = Spacing.sm,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = word.word,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = word.ipa,
                    style = AppTextStyles.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SaveWordButton(word = word.toLookedUp(partOfSpeech))
            if (isSignedIn) KnownToggle(known = known, onToggle = onToggleKnown)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            ToneLabel(text = stringResource(partOfSpeech.labelRes()), tone = SkyTone)
            if (word.isReview) {
                ToneLabel(
                    text = stringResource(R.string.grammar_label_review_word),
                    tone = LilacTone,
                )
            }
        }
        SaveWordFailedNote(words = listOf(word.word))
        Text(
            text = word.meaning,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        word.example?.let {
            Text(
                text = highlighted(it, word.word, PeachTone),
                style = AppTextStyles.ReadingBody,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        word.exampleTranslation?.let {
            Text(
                text = it,
                style = AppTextStyles.TranslationSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (word.collocations.isNotEmpty()) {
            Text(
                text = stringResource(R.string.grammar_label_collocations),
                style = AppTextStyles.KickerLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = word.collocations.joinToString(" · "),
                style = AppTextStyles.ReadingBody,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (word.wordFamily.isNotEmpty()) {
            Text(
                text = stringResource(R.string.grammar_label_word_family),
                style = AppTextStyles.KickerLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) { word.wordFamily.forEach { ToneLabel(text = it, tone = LilacTone) } }
        }
        word.trapNote?.let {
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = BlushTone.container,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = it,
                    style = AppTextStyles.Caption,
                    color = BlushTone.content,
                    modifier = Modifier.padding(Spacing.sm),
                )
            }
        }
    }
}

@Composable
private fun KnownToggle(
    known: Boolean,
    onToggle: () -> Unit,
) {
    val tone =
        if (known) {
            MintTone
        } else {
            TagTone(
                QuietFill,
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    val state =
        stringResource(
            if (known) R.string.grammar_state_selected else R.string.grammar_state_not_selected,
        )
    Surface(
        onClick = onToggle,
        shape = MaterialTheme.shapes.extraSmall,
        color = tone.container,
        border = BorderStroke(Dimens.borderHairline, if (known) tone.content else CardBorder),
        modifier =
            Modifier.semantics {
                role = Role.Checkbox
                stateDescription = state
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            if (known) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = tone.content,
                    modifier = Modifier.size(Spacing.md),
                )
            }
            Text(
                text = stringResource(R.string.grammar_action_mark_known),
                style = MaterialTheme.typography.labelMedium,
                color = tone.content,
            )
        }
    }
}

/** One round of the exercises: its best score, and the way in. */
@Composable
internal fun BlockCard(
    title: String,
    meta: String,
    best: UnitScore?,
    passMark: Int?,
    passed: Boolean,
    onClick: () -> Unit,
) {
    val correct = best?.correct
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (correct == null) {
                ToneLabel(text = stringResource(R.string.grammar_label_block_new), tone = SkyTone)
            } else {
                val isGood = passed || starsFor(correct, best.total, passMark) >= 2
                ToneLabel(
                    text = stringResource(R.string.grammar_label_block_best, correct, best.total),
                    tone = if (isGood) MintTone else PeachTone,
                )
            }
        }
        if (correct == null) {
            PrimaryButton(
                text = stringResource(R.string.grammar_action_start_block),
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            SecondaryButton(
                text = stringResource(R.string.grammar_action_retake),
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Best score of a block from the lesson progress. */
internal fun LessonProgress.bestOf(block: GrammarBlock): UnitScore? =
    if (block.key == GrammarBlock.MINI_TEST) {
        miniTest?.let { UnitScore(it.correct, it.total) }
    } else {
        quickCheckUnits[block.key.removePrefix(GrammarBlock.QUICK_CHECK_PREFIX)]
    }

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun UnitPagePreview() {
    ToeicSpaceTheme {
        Column(modifier = Modifier.padding(Spacing.md)) {
            UnitPage(
                KnowledgeUnit(
                    code = "CĐ01.1",
                    number = "1",
                    title = "Thành phần của câu",
                    mainIdea = "Một câu hoàn chỉnh cần ít nhất chủ ngữ và động từ.",
                    signals = listOf("S đứng trước V.", "V chia theo S."),
                    formula = "S + V (+ O / C)",
                    examples =
                        listOf(
                            KnowledgeExample(
                                "Our team sends a sales report every Friday.",
                                "Nhóm chúng tôi gửi báo cáo doanh số vào mỗi thứ Sáu.",
                                "Our team sends",
                            ),
                        ),
                    traps =
                        listOf(
                            KnowledgeTrap(
                                "Chọn V-ing sau chủ ngữ.",
                                "Câu vẫn thiếu V.",
                                "Loại V-ing trước.",
                                "5",
                            ),
                        ),
                    tip = "Tìm động từ đã chia trước tiên.",
                ),
            )
        }
    }
}

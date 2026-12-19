package com.toeicspace.android.feature.grammar.presentation.topic

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.PaperRow
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.grammar.domain.DiagramBox
import com.toeicspace.android.feature.grammar.domain.DiagramBranch
import com.toeicspace.android.feature.grammar.domain.DiagramRow
import com.toeicspace.android.feature.grammar.domain.DiagramStep
import com.toeicspace.android.feature.grammar.domain.DiagramTone
import com.toeicspace.android.feature.grammar.domain.GrammarDiagram
import com.toeicspace.android.feature.grammar.presentation.components.tone

private val TableCellWidth = 128.dp
private val BranchIndent = 20.dp

/** A theory diagram on a white card: its title, the drawing, then "Nhìn là nhớ". */
@Composable
internal fun DiagramCard(
    diagram: GrammarDiagram,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = PaperRow,
        border = BorderStroke(Dimens.borderHairline, CardBorder),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.smd),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            if (diagram.title.isNotBlank()) {
                Text(
                    text = diagram.title,
                    style = AppTextStyles.SectionTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            when (diagram) {
                is GrammarDiagram.Sequence -> SequenceDiagram(diagram)
                is GrammarDiagram.Tree -> TreeDiagram(diagram)
                is GrammarDiagram.Table -> TableDiagram(diagram)
                is GrammarDiagram.Steps -> StepsDiagram(diagram)
            }
            if (diagram.memoryHook.isNotBlank()) {
                Text(
                    text = stringResource(R.string.grammar_label_memory_hook),
                    style = AppTextStyles.HeroTagline,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = diagram.memoryHook,
                    style = AppTextStyles.ReadingBody,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** A coloured box with an optional label above and a note below. */
@Composable
private fun DiagramChip(
    box: DiagramBox,
    modifier: Modifier = Modifier,
) {
    val tone = box.tone.tone()
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        box.label?.let {
            Text(text = it, style = AppTextStyles.KickerLabel, color = tone.content)
        }
        Surface(
            shape = MaterialTheme.shapes.extraSmall,
            color = tone.container,
            border =
                if (box.highlight) {
                    BorderStroke(Dimens.strokeThin, tone.content)
                } else {
                    null
                },
        ) {
            Text(
                text = box.text,
                style = AppTextStyles.ListItemTitle,
                fontStyle = if (box.optional) FontStyle.Italic else FontStyle.Normal,
                color = tone.content,
                modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
            )
        }
        val note =
            listOfNotNull(
                box.note,
                if (box.optional) stringResource(R.string.grammar_label_optional) else null,
            )
        if (note.isNotEmpty()) {
            Text(
                text = note.joinToString(" · "),
                style = AppTextStyles.HelperText,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SequenceDiagram(diagram: GrammarDiagram.Sequence) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        diagram.boxes.forEachIndexed { i, box ->
            diagram.joiners.getOrNull(i)?.let { joiner ->
                Text(
                    text = joiner,
                    style = AppTextStyles.SectionTitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DiagramChip(box)
        }
    }
    diagram.fullSentence?.takeIf { it.isNotBlank() }?.let {
        Text(
            text = it,
            style = AppTextStyles.ReadingBody,
            fontStyle = FontStyle.Italic,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TreeDiagram(diagram: GrammarDiagram.Tree) {
    if (diagram.root.text.isNotBlank()) DiagramChip(diagram.root)
    Column(
        modifier = Modifier.padding(start = BranchIndent),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        diagram.branches.forEach { branch: DiagramBranch ->
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = "└",
                    style = AppTextStyles.SectionTitle,
                    color = MaterialTheme.colorScheme.outline,
                )
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    DiagramChip(branch.box)
                    if (branch.children.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            branch.children.forEach { DiagramChip(it) }
                        }
                    }
                }
            }
        }
    }
}

/** Tables scroll sideways on a phone instead of squeezing their columns. */
@Composable
private fun TableDiagram(diagram: GrammarDiagram.Table) {
    Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            TableCell(text = diagram.corner.orEmpty(), tone = DiagramTone.SOFT, header = true)
            diagram.columns.forEach { TableCell(text = it.text, tone = it.tone, header = true) }
        }
        diagram.rows.forEach { row: DiagramRow ->
            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                TableCell(text = row.label.text, tone = row.label.tone, header = true)
                diagram.columns.indices.forEach { i ->
                    TableCell(text = row.cells.getOrElse(i) { "" }, tone = null)
                }
            }
        }
    }
    diagram.caption?.takeIf { it.isNotBlank() }?.let {
        Text(
            text = it,
            style = AppTextStyles.Caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TableCell(
    text: String,
    tone: DiagramTone?,
    header: Boolean = false,
) {
    val colors = tone?.tone()
    Text(
        text = text,
        style = if (header) AppTextStyles.SectionTitle else AppTextStyles.ReadingBody,
        color = colors?.content ?: MaterialTheme.colorScheme.onSurface,
        modifier =
            Modifier
                .width(TableCellWidth)
                .fillMaxHeight()
                .background(colors?.container ?: PaperRow)
                .padding(Spacing.sm),
    )
}

@Composable
private fun StepsDiagram(diagram: GrammarDiagram.Steps) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        diagram.topLabel?.let {
            Text(
                text = "↑ $it",
                style = AppTextStyles.Caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        diagram.steps.forEachIndexed { i, step: DiagramStep ->
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = "${i + 1}",
                    style = AppTextStyles.SectionTitle,
                    color =
                        step.box.tone
                            .tone()
                            .content,
                )
                Column(modifier = Modifier.widthIn(min = 0.dp).fillMaxWidth()) {
                    DiagramChip(step.box, modifier = Modifier.fillMaxWidth())
                    step.yes?.let {
                        Text(
                            text = stringResource(R.string.grammar_label_diagram_yes, it),
                            style = AppTextStyles.Caption,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    step.no?.let {
                        Text(
                            text = stringResource(R.string.grammar_label_diagram_no, it),
                            style = AppTextStyles.Caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        diagram.bottomLabel?.let {
            Text(
                text = "↓ $it",
                style = AppTextStyles.Caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DiagramPreview() {
    ToeicSpaceTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            DiagramCard(
                GrammarDiagram.Sequence(
                    title = "Câu tối thiểu cần gì?",
                    memoryHook = "Câu nào cũng cần S và V.",
                    boxes =
                        listOf(
                            DiagramBox(
                                "Our team",
                                DiagramTone.FOCUS,
                                label = "S",
                                highlight = true,
                            ),
                            DiagramBox("sends", DiagramTone.FOCUS, label = "V", highlight = true),
                            DiagramBox("a report", DiagramTone.SOFT, label = "O"),
                            DiagramBox(
                                "every Friday",
                                DiagramTone.SOFT,
                                label = "Trạng ngữ",
                                optional = true,
                            ),
                        ),
                    joiners = listOf(null, null, null, null),
                ),
            )
            DiagramCard(
                GrammarDiagram.Table(
                    title = "So sánh",
                    memoryHook = "",
                    corner = null,
                    columns =
                        listOf(
                            DiagramBox("A / AN", DiagramTone.MAIN),
                            DiagramBox("THE", DiagramTone.TRAP),
                        ),
                    rows =
                        listOf(
                            DiagramRow(
                                DiagramBox("Khi nào", DiagramTone.SOFT),
                                listOf("Lần đầu", "Đã biết"),
                            ),
                        ),
                ),
            )
        }
    }
}

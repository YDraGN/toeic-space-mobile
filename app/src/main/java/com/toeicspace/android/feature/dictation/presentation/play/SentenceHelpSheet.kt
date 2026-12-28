package com.toeicspace.android.feature.dictation.presentation.play

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SegmentedTabs
import com.toeicspace.android.core.ui.components.SheetPage
import com.toeicspace.android.core.ui.components.SheetTitle
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicSheet
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.dictation.domain.DictationKeyword
import com.toeicspace.android.feature.dictation.domain.DictationSkeleton
import com.toeicspace.android.feature.vocabulary.presentation.save.SaveWordButton
import com.toeicspace.android.feature.vocabulary.presentation.save.SaveWordFailedNote

private enum class HelpTab { MEANING, KEYWORDS }

/** The key in the play header that opens the meaning and the keywords of the sentence. */
@Composable
internal fun SentenceHelp(state: DictationPlayUiState) {
    val skeleton = state.skeleton ?: return
    if (skeleton.translation.isBlank() && skeleton.keywords.isEmpty()) return
    var isOpen by rememberSaveable(state.index) { mutableStateOf(false) }
    ToeicIconButton(
        onClick = { isOpen = true },
        contentDescription = stringResource(R.string.dictation_title_help),
    ) {
        Icon(painter = painterResource(R.drawable.ic_lightbulb), contentDescription = null)
    }
    if (isOpen) {
        ToeicSheet(onDismiss = { isOpen = false }) {
            HelpBody(
                skeleton = skeleton,
                isOpenYet = state.showSupport,
                isGated = state.supportGated,
                onDismiss = { isOpen = false },
            )
        }
    }
}

/** [isGated]: at this level the help opens after the first check; until then only the note shows. */
@Composable
private fun HelpBody(
    skeleton: DictationSkeleton,
    isOpenYet: Boolean,
    isGated: Boolean,
    onDismiss: () -> Unit,
) {
    val tabs =
        buildList {
            if (skeleton.translation.isNotBlank()) add(HelpTab.MEANING)
            if (skeleton.keywords.isNotEmpty()) add(HelpTab.KEYWORDS)
        }
    var tab by rememberSaveable { mutableStateOf(tabs.first()) }
    SheetTitle(text = stringResource(R.string.dictation_title_help))
    if (isOpenYet) {
        if (tabs.size > 1) {
            SegmentedTabs(
                items = tabs,
                selected = tab,
                label = {
                    stringResource(
                        when (it) {
                            HelpTab.MEANING -> R.string.dictation_label_meaning
                            HelpTab.KEYWORDS -> R.string.dictation_label_keywords
                        },
                    )
                },
                onSelect = { tab = it },
            )
        }
        when (tab) {
            HelpTab.MEANING ->
                Text(
                    text = skeleton.translation,
                    style = AppTextStyles.TranslationLarge,
                    color = OceanicInk,
                )
            HelpTab.KEYWORDS -> KeywordChips(skeleton.keywords)
        }
    }
    if (isGated) GateNote()
    PrimaryButton(
        text = stringResource(R.string.dictation_action_keep_writing),
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeywordChips(keywords: List<DictationKeyword>) {
    val shape = MaterialTheme.shapes.small
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        keywords.forEach { keyword ->
            Row(
                modifier =
                    Modifier
                        .background(MintTone.container, shape)
                        .border(Dimens.strokeThin, CardBorder, shape)
                        .padding(start = Spacing.smd),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text =
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                append(keyword.word)
                            }
                            if (keyword.meaning.isNotBlank()) append(" · ${keyword.meaning}")
                        },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MintTone.content,
                    modifier = Modifier.weight(1f, fill = false),
                )
                SaveWordButton(word = keyword.toLookedUp())
            }
        }
    }
    SaveWordFailedNote(words = keywords.map { it.word })
}

@Composable
private fun GateNote() {
    val shape = MaterialTheme.shapes.small
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(SkyTone.container, shape)
                .border(Dimens.strokeThin, CardBorder, shape)
                .padding(Spacing.smd),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_lightbulb),
            contentDescription = null,
            tint = SkyTone.content,
            modifier = Modifier.size(Dimens.iconSm),
        )
        Text(
            text = stringResource(R.string.dictation_msg_support_gated),
            style = MaterialTheme.typography.titleSmall,
            color = SkyTone.content,
        )
    }
}

@ThemePreviews
@Composable
private fun SentenceHelpPreview() {
    PreviewTheme {
        SheetPage(mascotResId = null) {
            HelpBody(
                skeleton =
                    DictationSkeleton(
                        words = emptyList(),
                        translation = "",
                        keywords =
                            listOf(
                                DictationKeyword("village", "ngôi làng", "noun", ""),
                                DictationKeyword("bananas", "quả chuối", "noun", ""),
                                DictationKeyword("sold", "được bán", "verb", ""),
                            ),
                        ipa = "",
                        notes = emptyList(),
                    ),
                isOpenYet = true,
                isGated = true,
                onDismiss = {},
            )
        }
    }
}

package com.toeicspace.android.feature.dictation.presentation.play

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.ListenIconButton
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SheetPage
import com.toeicspace.android.core.ui.components.SheetTitle
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicSheet
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.dictation.domain.DictationVoice

private val RowMinHeight = 60.dp
private val MarkerSize = 22.dp
private val MarkerDot = 10.dp

/**
 * The voice picked in the open sheet. Picking only marks a row; the voice in use changes with
 * [confirm], and closing the sheet any other way keeps it.
 */
@Stable
internal class VoiceChoice(
    private val current: String,
    picked: String = current,
) {
    var picked by mutableStateOf(picked)
        private set

    fun pick(key: String) {
        picked = key
    }

    /** Hands the picked voice over, unless it is the one already in use. */
    fun confirm(onSelect: (String) -> Unit) {
        if (picked != current) onSelect(picked)
    }

    companion object {
        fun saver(current: String): Saver<VoiceChoice, String> =
            Saver(save = { it.picked }, restore = { VoiceChoice(current, it) })
    }
}

/** The key in the play header that opens [VoiceSheet]; a screen reader hears the voice in use. */
@Composable
internal fun VoicePicker(
    voices: List<DictationVoice>,
    selected: String,
    isPlaying: Boolean,
    onSelect: (String) -> Unit,
    onPreview: ((String) -> Unit)?,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val current = voices.firstOrNull { it.key == selected }
    val description = stringResource(R.string.dictation_cd_voice)
    ToeicIconButton(
        onClick = { open = true },
        contentDescription = description + (current?.let { ": ${it.name}" } ?: ""),
    ) {
        Icon(painter = painterResource(R.drawable.ic_headphones), contentDescription = null)
    }
    if (open) {
        VoiceSheet(
            voices = voices,
            selected = selected,
            isPlaying = isPlaying,
            onSelect = onSelect,
            onPreview = onPreview,
            onDismiss = { open = false },
        )
    }
}

@Composable
private fun VoiceSheet(
    voices: List<DictationVoice>,
    selected: String,
    isPlaying: Boolean,
    onSelect: (String) -> Unit,
    onPreview: ((String) -> Unit)?,
    onDismiss: () -> Unit,
) {
    val choice =
        rememberSaveable(selected, saver = VoiceChoice.saver(selected)) { VoiceChoice(selected) }
    ToeicSheet(
        onDismiss = onDismiss,
        footer = {
            VoiceConfirmButton {
                choice.confirm(onSelect)
                onDismiss()
            }
        },
    ) { VoiceSheetContent(voices, choice, isPlaying, onPreview) }
}

@Composable
private fun VoiceConfirmButton(onClick: () -> Unit) {
    PrimaryButton(
        text = stringResource(R.string.dictation_action_confirm_voice),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Voices grouped by accent, in the server's order; the picked one is marked like a game pick. */
@Composable
private fun VoiceSheetContent(
    voices: List<DictationVoice>,
    choice: VoiceChoice,
    isPlaying: Boolean,
    onPreview: ((String) -> Unit)?,
) {
    val groups = remember(voices) { voices.groupBy { it.accentLabel }.toList() }
    var previewed by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        SheetTitle(text = stringResource(R.string.dictation_title_voice_sheet))
        if (onPreview != null) {
            Text(
                text = stringResource(R.string.dictation_body_voice_sheet),
                style = AppTextStyles.ReadingBody,
                color = InkSoft,
            )
        }
    }
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        groups.forEach { (accent, list) ->
            Text(
                text = stringResource(R.string.dictation_label_voice_group, accent),
                style = MaterialTheme.typography.titleSmall,
                color = OceanicInk,
                modifier = Modifier.semantics { heading() },
            )
            list.forEach { voice ->
                VoiceRow(
                    voice = voice,
                    isSelected = voice.key == choice.picked,
                    isPlaying = isPlaying && previewed == voice.key,
                    onSelect = { choice.pick(voice.key) },
                    onPreview =
                        onPreview?.let { preview ->
                            {
                                previewed = voice.key
                                preview(voice.key)
                            }
                        },
                )
            }
        }
    }
}

@Composable
private fun VoiceRow(
    voice: DictationVoice,
    isSelected: Boolean,
    isPlaying: Boolean,
    onSelect: () -> Unit,
    onPreview: (() -> Unit)?,
) {
    val colors = LocalToeicColors.current
    val shape = MaterialTheme.shapes.small
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = RowMinHeight)
                .clip(shape)
                .background(if (isSelected) colors.tint else colors.card)
                .border(Dimens.strokeThin, if (isSelected) colors.accent else colors.line, shape)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onSelect)
                .padding(start = Spacing.smd, end = Spacing.sm)
                .padding(vertical = Spacing.space6),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        VoiceMark(isSelected)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = voice.name,
                style = MaterialTheme.typography.titleSmall,
                color = OceanicInk,
            )
            Text(text = voice.genderLabel, style = AppTextStyles.Caption, color = InkSoft)
        }
        if (onPreview != null) {
            ListenIconButton(
                onClick = onPreview,
                contentDescription =
                    stringResource(
                        R.string.dictation_cd_preview_voice,
                        voice.name,
                    ),
                isPlaying = isPlaying,
            )
        }
    }
}

/** A radio mark: an empty ring, or a filled one for the voice in use. */
@Composable
private fun VoiceMark(isSelected: Boolean) {
    Box(
        modifier =
            Modifier
                .size(MarkerSize)
                .border(
                    Dimens.strokeThin,
                    if (isSelected) AccentBlue else CardBorder,
                    CircleShape,
                ),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) Box(Modifier.size(MarkerDot).background(AccentBlue, CircleShape))
    }
}

private val PreviewVoices =
    listOf(
        DictationVoice("andrew", "Andrew", "Mỹ", "Nam"),
        DictationVoice("emma", "Emma", "Mỹ", "Nữ"),
        DictationVoice("ryan", "Ryan", "Anh", "Nam"),
        DictationVoice("sonia", "Sonia", "Anh", "Nữ"),
        DictationVoice("natasha", "Natasha", "Úc", "Nữ"),
        DictationVoice("connor", "Connor", "Ireland", "Nam"),
    )

@ThemePreviews
@Composable
private fun VoiceSheetPreview() {
    PreviewTheme {
        SheetPage(mascotResId = null, footer = { VoiceConfirmButton {} }) {
            VoiceSheetContent(PreviewVoices, VoiceChoice("emma"), isPlaying = false) {}
        }
    }
}

@ThemePreviews
@Composable
private fun VoicePickerPreview() {
    PreviewTheme { VoicePicker(PreviewVoices, "andrew", isPlaying = false, {}, {}) }
}

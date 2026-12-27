package com.toeicspace.android.feature.dictation.presentation.play

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.CoralBadge
import com.toeicspace.android.core.ui.theme.DeepSeaFill
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.NightSea
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.SeaDeep
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SubtleBorder
import com.toeicspace.android.core.ui.theme.SunlitGold
import com.toeicspace.android.core.ui.theme.TaglineCream
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.dictation.domain.DictationVoice
import com.toeicspace.android.feature.dictation.presentation.components.PixelShape

private val TriggerNameMaxWidth = 96.dp
private val RowMinHeight = 56.dp
private val MarkerSize = 18.dp
private val MarkerDot = 8.dp
private val SheetMaxWidth = 560.dp

/**
 * The voice trigger in the play screen's top bar: a small pixel button, like the listen button,
 * with the voice in use. Opens [VoiceSheet].
 */
@Composable
internal fun VoicePicker(
    voices: List<DictationVoice>,
    selected: String,
    onSelect: (String) -> Unit,
    onPreview: ((String) -> Unit)?,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val current = voices.firstOrNull { it.key == selected }
    val description = stringResource(R.string.dictation_cd_voice)
    val shape = PixelShape(step = 3.dp)
    Row(
        modifier =
            Modifier
                .heightIn(min = Dimens.progressMd)
                .background(DeepSeaFill, shape)
                .border(BorderStroke(Dimens.strokeThin, NightSea), shape)
                .clickable(role = Role.Button, onClickLabel = description) { open = true }
                .semantics {
                    contentDescription =
                        description + (current?.let { ": ${it.name}" } ?: "")
                }.padding(horizontal = Spacing.smd, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_headphones),
            contentDescription = null,
            tint = TaglineCream,
            modifier = Modifier.size(Dimens.iconSm),
        )
        if (current != null) {
            Text(
                text = current.name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = OnHero,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = TriggerNameMaxWidth),
            )
        }
    }
    if (open) {
        VoiceSheet(
            voices = voices,
            selected = selected,
            onSelect = {
                open = false
                onSelect(it)
            },
            onPreview = onPreview,
            onDismiss = { open = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoiceSheet(
    voices: List<DictationVoice>,
    selected: String,
    onSelect: (String) -> Unit,
    onPreview: ((String) -> Unit)?,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
        sheetMaxWidth = SheetMaxWidth,
        containerColor = CardSurface,
    ) {
        VoiceSheetContent(voices, selected, onSelect, onPreview)
    }
}

/** Voices grouped by accent, in the server's order; the voice in use is marked like a game pick. */
@Composable
private fun VoiceSheetContent(
    voices: List<DictationVoice>,
    selected: String,
    onSelect: (String) -> Unit,
    onPreview: ((String) -> Unit)?,
) {
    val groups = remember(voices) { voices.groupBy { it.accentLabel }.toList() }
    LazyColumn(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        item(key = "header") {
            Column(
                modifier = Modifier.padding(horizontal = Spacing.lg).padding(bottom = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = stringResource(R.string.dictation_label_voice_kicker),
                    style = AppTextStyles.HeroTagline,
                    color = CoralBadge,
                )
                Text(
                    text = stringResource(R.string.dictation_title_voice_sheet),
                    style = MaterialTheme.typography.headlineSmall,
                    color = OceanicInk,
                    modifier = Modifier.semantics { heading() },
                )
                if (onPreview != null) {
                    Text(
                        text = stringResource(R.string.dictation_body_voice_sheet),
                        style = AppTextStyles.Caption,
                        color = InkSoft,
                    )
                }
            }
        }
        groups.forEach { (accent, list) ->
            item(key = "accent-$accent") {
                Text(
                    text = stringResource(R.string.dictation_label_voice_group, accent),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = SeaDeep,
                    modifier =
                        Modifier
                            .padding(horizontal = Spacing.lg)
                            .padding(top = Spacing.smd)
                            .semantics { heading() },
                )
            }
            items(list, key = { it.key }) { voice ->
                VoiceRow(
                    voice = voice,
                    isSelected = voice.key == selected,
                    onSelect = { onSelect(voice.key) },
                    onPreview = onPreview?.let { { it(voice.key) } },
                )
            }
        }
        item(key = "bottom") { Box(Modifier.padding(bottom = Spacing.lg)) }
    }
}

@Composable
private fun VoiceRow(
    voice: DictationVoice,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onPreview: (() -> Unit)?,
) {
    val shape = PixelShape(step = 3.dp)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.md)
                .heightIn(min = RowMinHeight)
                .then(
                    if (isSelected) {
                        Modifier
                            .background(CardSurface, shape)
                            .border(BorderStroke(Dimens.strokeThin, SeaDeep), shape)
                    } else {
                        Modifier.border(BorderStroke(Dimens.strokeThin, CardBorder), shape)
                    },
                ).selectable(selected = isSelected, role = Role.RadioButton, onClick = onSelect)
                .padding(start = Spacing.md, end = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        PixelMarker(isSelected)
        Column(modifier = Modifier.weight(1f).padding(vertical = Spacing.sm)) {
            Text(
                text = voice.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = OceanicInk,
            )
            Text(
                text = voice.genderLabel,
                style = AppTextStyles.Caption,
                color = InkSoft,
            )
        }
        if (onPreview != null) {
            IconButton(onClick = onPreview) {
                Icon(
                    painter = painterResource(R.drawable.ic_volume),
                    contentDescription =
                        stringResource(
                            R.string.dictation_cd_preview_voice,
                            voice.name,
                        ),
                    tint = SeaDeep,
                    modifier = Modifier.size(Dimens.iconSm),
                )
            }
        }
    }
}

/** A pixel radio: an empty frame, or a sea frame with a gold pixel when picked. */
@Composable
private fun PixelMarker(isSelected: Boolean) {
    val shape = PixelShape(step = 2.dp, steps = 1)
    Box(
        modifier =
            Modifier
                .size(MarkerSize)
                .background(if (isSelected) DeepSeaFill else CardSurface, shape)
                .border(
                    BorderStroke(Dimens.strokeThin, if (isSelected) NightSea else SubtleBorder),
                    shape,
                ),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) Box(Modifier.size(MarkerDot).background(SunlitGold))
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

@Preview(name = "Voice sheet", widthDp = 380, showBackground = true, backgroundColor = 0xFFFFF8E8)
@Composable
private fun VoiceSheetPreview() {
    ToeicSpaceTheme { VoiceSheetContent(PreviewVoices, "emma", {}, {}) }
}

@Preview(
    name = "Voice sheet large font",
    widthDp = 360,
    fontScale = 1.5f,
    showBackground = true,
    backgroundColor = 0xFFFFF8E8,
)
@Composable
private fun VoiceSheetLargeFontPreview() {
    ToeicSpaceTheme { VoiceSheetContent(PreviewVoices, "andrew", {}, null) }
}

@Preview(name = "Voice trigger", showBackground = true, backgroundColor = 0xFFE7FAFF)
@Composable
private fun VoicePickerPreview() {
    ToeicSpaceTheme { VoicePicker(PreviewVoices, "andrew", {}, {}) }
}

package com.toeicspace.android.feature.studytools.presentation.components

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.IconTile
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.BrandBlue
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.domain.StudyKind
import com.toeicspace.android.feature.studytools.presentation.studyContentTitle

private val SwitchWidth = 50.dp
private val SwitchHeight = 29.dp
private val ThumbSize = 21.dp
private val ThumbGap = 4.dp
private val FieldMinHeight = 52.dp
private val ContentTileSize = 44.dp

@get:DrawableRes
internal val StudyKind.iconRes: Int
    get() =
        when (this) {
            StudyKind.DICTATION -> R.drawable.ic_headphones
            StudyKind.NEWS -> R.drawable.ic_newspaper
            StudyKind.GRAMMAR -> R.drawable.ic_pencil
            StudyKind.VOCABULARY -> R.drawable.ic_notepad
            StudyKind.VIDEO -> R.drawable.ic_video
            StudyKind.PART -> R.drawable.ic_target
            StudyKind.EXAM -> R.drawable.ic_file_text
            StudyKind.COURSE -> R.drawable.ic_graduation_cap
        }

@Composable
internal fun StudyKind.tone(): TagTone =
    when (this) {
        StudyKind.DICTATION, StudyKind.PART -> SkyTone
        StudyKind.NEWS, StudyKind.EXAM -> PeachTone
        StudyKind.GRAMMAR, StudyKind.COURSE -> LilacTone
        StudyKind.VOCABULARY -> MintTone
        StudyKind.VIDEO -> BlushTone
    }

/** The study tools on a tablet: standing, lying, and lying in the dark. */
@Preview(name = "Tablet portrait", widthDp = 800, heightDp = 1280)
@Preview(name = "Tablet landscape", widthDp = 1280, heightDp = 800)
@Preview(name = "Tablet dark", widthDp = 1280, heightDp = 800, uiMode = UI_MODE_NIGHT_YES)
internal annotation class TabletPreviews

/** The app's own switch: outlined like a key. [label] is what a screen reader calls it. */
@Composable
internal fun StudySwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val start by animateDpAsState(
        targetValue = if (checked) SwitchWidth - ThumbSize - ThumbGap else ThumbGap,
        label = "SwitchThumb",
    )
    // The touch area is a full key around the smaller switch.
    Box(
        modifier =
            modifier
                .size(width = SwitchWidth, height = Dimens.smallKeySize)
                .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
                .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(width = SwitchWidth, height = SwitchHeight)
                    .background(if (checked) BrandBlue else QuietFill, PillShape)
                    .border(Dimens.strokeThin, CardBorder, PillShape),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier =
                    Modifier
                        .offset { IntOffset(start.roundToPx(), 0) }
                        .size(ThumbSize)
                        .background(if (checked) OnHero else CardSurface, CircleShape)
                        .border(Dimens.strokeSoft, CardBorder, CircleShape),
            )
        }
    }
}

/** The name of a group of controls in a form. */
@Composable
internal fun FormLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = AppTextStyles.Caption,
        fontWeight = FontWeight.Bold,
        color = OceanicInk,
        modifier = modifier,
    )
}

/** Looks like a field, but opens something to choose [value] from. */
@Composable
internal fun PickerField(
    label: String,
    value: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isOpen: Boolean = false,
) {
    val shape = MaterialTheme.shapes.small
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        FormLabel(text = label)
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = FieldMinHeight)
                    .clip(shape)
                    .background(CardSurface)
                    .border(Dimens.strokeThin, if (isOpen) AccentBlue else CardBorder, shape)
                    .clickable(role = Role.DropdownList, onClickLabel = label, onClick = onClick)
                    .padding(horizontal = Spacing.smd, vertical = Spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = AccentBlue,
                modifier = Modifier.size(Dimens.iconSm),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = OceanicInk,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painter = painterResource(R.drawable.ic_chevron_down),
                contentDescription = null,
                tint = OceanicInk,
                modifier = Modifier.size(Dimens.iconSm),
            )
        }
    }
}

/** One line of advice in a tinted, outlined band; [action] is a link under it. */
@Composable
internal fun NoteBand(
    text: String,
    tone: TagTone,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int = R.drawable.ic_bell,
    action: (@Composable () -> Unit)? = null,
) {
    val shape = MaterialTheme.shapes.small
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(tone.container, shape)
                .border(Dimens.strokeThin, CardBorder, shape)
                .padding(horizontal = Spacing.smd, vertical = Spacing.smd),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tone.content,
            modifier = Modifier.size(Dimens.iconSm),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = text, style = MaterialTheme.typography.titleSmall, color = tone.content)
            action?.invoke()
        }
    }
}

/** The chosen lesson with "Đổi" at its end; [content] null offers to choose one. */
@Composable
internal fun ContentCard(
    content: StudyContent?,
    emptyTitle: String,
    body: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    raised: Boolean = true,
) {
    ToeicCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(Spacing.smd),
        raised = raised,
        onClick = onClick,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(
                iconRes = content?.kind?.iconRes ?: R.drawable.ic_clock,
                tone = content?.kind?.tone() ?: SkyTone,
                size = ContentTileSize,
            )
            ContentText(
                title =
                    content?.let {
                        studyContentTitle(
                            LocalResources.current,
                            it,
                        )
                    } ?: emptyTitle,
                body = body,
                modifier = Modifier.weight(1f),
            )
            Text(
                text =
                    stringResource(
                        if (content ==
                            null
                        ) {
                            R.string.study_action_choose
                        } else {
                            R.string.study_action_change
                        },
                    ),
                style = MaterialTheme.typography.labelLarge,
                color = AccentBlue,
            )
        }
    }
}

/** A title with one quiet line under it. */
@Composable
internal fun ContentText(
    title: String,
    body: String?,
    modifier: Modifier = Modifier,
    titleColor: Color = OceanicInk,
    bodyColor: Color = InkSoft,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = titleColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!body.isNullOrEmpty()) {
            Text(
                text = body,
                style = AppTextStyles.Caption,
                color = bodyColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@ThemePreviews
@Composable
private fun StudyControlsPreview() {
    PreviewTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            ContentCard(
                content = StudyContent(StudyKind.DICTATION, id = "4", group = "1", order = 4),
                emptyTitle = "",
                body = "Vào bài này khi bắt đầu",
                onClick = {},
            )
            PickerField(
                label = "Giờ học",
                value = "20:00",
                iconRes = R.drawable.ic_clock,
                onClick = {},
            )
            NoteBand(text = "Oysteic nhắc bạn lúc 19:30, từ T2 đến T6.", tone = MintTone)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.smd)) {
                StudySwitch(checked = true, onCheckedChange = {}, label = "Bật")
                StudySwitch(checked = false, onCheckedChange = {}, label = "Tắt")
            }
        }
    }
}

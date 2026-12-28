package com.toeicspace.android.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceShapes

private val TileSize = 42.dp
private val TileShape = RoundedCornerShape(12.dp)
private val ChevronSize = 16.dp

/** Square icon in its [tone], the mark of a kind of work or a game. */
@Composable
fun IconTile(
    @DrawableRes iconRes: Int,
    tone: TagTone,
    modifier: Modifier = Modifier,
    size: Dp = TileSize,
) {
    Box(
        modifier =
            modifier
                .size(size)
                .background(tone.container, TileShape)
                .border(Dimens.strokeThin, LocalToeicColors.current.line, TileShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = tone.content,
            modifier = Modifier.size(Dimens.iconSm),
        )
    }
}

/**
 * One thing to do: icon, title, a line about it and the word that opens it. [isDone] turns the row
 * mint with a tick in place of the action.
 */
@Composable
fun TaskRow(
    title: String,
    body: String,
    @DrawableRes iconRes: Int,
    actionText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: TagTone = SkyTone,
    isDone: Boolean = false,
) {
    val colors = LocalToeicColors.current
    Surface(
        onClick = onClick,
        enabled = !isDone,
        modifier = modifier.fillMaxWidth(),
        shape = ToeicSpaceShapes.medium,
        color = if (isDone) colors.mint.container else colors.card,
        border = BorderStroke(Dimens.strokeThin, colors.line),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.smd, vertical = Spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(iconRes = iconRes, tone = tone)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = body,
                    style = AppTextStyles.Caption,
                    color = colors.inkSoft,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isDone) {
                RowMark(
                    text = stringResource(id = R.string.common_label_done),
                    iconRes = R.drawable.ic_check,
                    isIconFirst = true,
                )
            } else {
                RowMark(text = actionText, iconRes = R.drawable.ic_chevron_right)
            }
        }
    }
}

@Composable
private fun RowMark(
    text: String,
    @DrawableRes iconRes: Int,
    isIconFirst: Boolean = false,
) {
    val colors = LocalToeicColors.current
    val color = if (isIconFirst) colors.mint.content else colors.accent
    val icon: @Composable () -> Unit = {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(ChevronSize),
        )
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isIconFirst) icon()
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = color)
        if (!isIconFirst) icon()
    }
}

@ThemePreviews
@Composable
private fun TaskRowPreview() {
    PreviewTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            TaskRow(
                title = "Ôn 18 từ đến hạn",
                body = "Đã ôn 3 từ hôm nay",
                iconRes = R.drawable.ic_vocabulary,
                tone = MintTone,
                actionText = "Ôn ngay",
                onClick = {},
            )
            TaskRow(
                title = "Đọc một bài báo ngắn",
                body = "TOEIC 650",
                iconRes = R.drawable.ic_newspaper,
                tone = PeachTone,
                actionText = "Đọc",
                onClick = {},
                isDone = true,
            )
        }
    }
}

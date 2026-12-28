package com.toeicspace.android.feature.classes.presentation.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.IconTile
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme

/** Leads from the class page to one part of the class. */
@Composable
internal fun ClassEntryCard(
    @DrawableRes iconRes: Int,
    title: String,
    body: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalToeicColors.current
    ToeicCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(Spacing.smd),
        onClick = onClick,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(iconRes = iconRes, tone = SkyTone)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink,
                )
                Text(text = body, style = AppTextStyles.Caption, color = colors.inkSoft)
            }
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(Dimens.iconSm),
            )
        }
    }
}

/** One room of a class as a coloured key: assignments, materials, feed or results. */
@Composable
internal fun RowScope.ClassEntryTile(
    @DrawableRes iconRes: Int,
    title: String,
    body: String,
    tone: TagTone,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    Row(
        modifier =
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(shape)
                .background(tone.container)
                .border(Dimens.strokeThin, CardBorder, shape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(Spacing.smd),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tone.content,
            modifier = Modifier.size(Dimens.iconSm),
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = tone.content,
            )
            Text(text = body, style = AppTextStyles.HelperText, color = tone.content)
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun ClassEntryCardPreview() {
    ToeicSpaceTheme {
        ClassEntryCard(R.drawable.ic_message, "Bảng tin", "Thông báo và thảo luận", onClick = {})
    }
}

package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing

/**
 * Two to four views of the same content in one framed strip; the chosen one is a white key. A view that is
 * [isDone] carries a tick.
 */
@Composable
fun <T> SegmentedTabs(
    items: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    isDone: (T) -> Boolean = { false },
) {
    val shape = MaterialTheme.shapes.medium
    val keyShape = MaterialTheme.shapes.small
    Row(
        modifier =
            modifier
                .height(IntrinsicSize.Min)
                .clip(shape)
                .background(SkyTone.container)
                .border(Dimens.strokeThin, CardBorder, shape)
                .padding(Spacing.xs)
                .selectableGroup(),
    ) {
        items.forEach { item ->
            val isSelected = item == selected
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(keyShape)
                        .then(
                            if (isSelected) {
                                Modifier
                                    .background(CardSurface)
                                    .border(Dimens.strokeThin, CardBorder, keyShape)
                            } else {
                                Modifier
                            },
                        ).selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = { onSelect(item) },
                        ).padding(horizontal = Spacing.xs, vertical = Spacing.smd),
                contentAlignment = Alignment.Center,
            ) {
                val color = if (isSelected) AccentBlue else OceanicInk
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isDone(item)) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = stringResource(R.string.common_label_done),
                            tint = color,
                            modifier = Modifier.size(Spacing.md),
                        )
                    }
                    Text(
                        text = label(item),
                        style = MaterialTheme.typography.titleSmall,
                        color = color,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun SegmentedTabsPreview() {
    PreviewTheme {
        SegmentedTabs(
            items = listOf("Lời thoại", "Điền từ", "Viết lại"),
            selected = "Điền từ",
            label = { it },
            onSelect = {},
            modifier = Modifier.padding(Spacing.md),
        )
    }
}

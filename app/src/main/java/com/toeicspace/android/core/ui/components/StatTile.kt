package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone

private val TileShape = RoundedCornerShape(12.dp)

/** One number with its unit below it, in a [tone] or on the quiet blue of the page. */
@Composable
fun StatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    tone: TagTone? = null,
) {
    val colors = LocalToeicColors.current
    val ink = tone?.content ?: colors.ink
    Column(
        modifier =
            modifier
                .background(tone?.container ?: colors.tint, TileShape)
                .border(Dimens.strokeThin, colors.line, TileShape)
                .padding(horizontal = Spacing.xs, vertical = Spacing.sm)
                .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = ink,
            textAlign = TextAlign.Center,
        )
        Text(
            text = label,
            style = AppTextStyles.HelperText,
            color = ink,
            textAlign = TextAlign.Center,
        )
    }
}

@ThemePreviews
@Composable
private fun StatTilePreview() {
    PreviewTheme {
        Row(
            modifier = Modifier.padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            StatTile(value = "28", label = "câu", modifier = Modifier.weight(1f))
            StatTile(
                value = "26/28",
                label = "câu đạt",
                tone = MintTone,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

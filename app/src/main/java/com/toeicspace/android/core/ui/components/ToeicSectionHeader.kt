package com.toeicspace.android.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone

private val TileSize = 32.dp
private val TileShape = RoundedCornerShape(10.dp)
private val TileIconSize = 18.dp

/** Title of a page section: an icon tile in the section's [tone], the title, then [trailing]. */
@Composable
fun ToeicSectionHeader(
    title: String,
    @DrawableRes iconRes: Int,
    modifier: Modifier = Modifier,
    tone: TagTone = SkyTone,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(TileSize)
                    .background(tone.container, TileShape)
                    .border(Dimens.strokeSoft, tone.content, TileShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = tone.content,
                modifier = Modifier.size(TileIconSize),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = OceanicInk,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        trailing()
    }
}

@ThemePreviews
@Composable
private fun ToeicSectionHeaderPreview() {
    PreviewTheme {
        ToeicSectionHeader(
            title = "Bài tập được giao",
            iconRes = R.drawable.ic_file_text,
            tone = PeachTone,
            modifier = Modifier.padding(Spacing.md),
        ) {
            ToneLabel(text = "2 cần làm", tone = PeachTone)
        }
    }
}

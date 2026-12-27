package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.Spacing

const val MAX_STARS = 3

/** [count] of three stars, read out as "2 trên 3 sao". */
@Composable
fun StarRow(
    count: Int,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
) {
    val description = stringResource(R.string.common_cd_stars, count, MAX_STARS)
    Row(modifier = modifier.clearAndSetSemantics { contentDescription = description }) {
        repeat(MAX_STARS) { index ->
            Image(
                painter =
                    painterResource(
                        if (index < count) R.drawable.img_star else R.drawable.img_star_off,
                    ),
                contentDescription = null,
                modifier = Modifier.size(size),
            )
        }
    }
}

@ThemePreviews
@Composable
private fun StarRowPreview() {
    PreviewTheme { StarRow(count = 2, modifier = Modifier.padding(Spacing.md)) }
}

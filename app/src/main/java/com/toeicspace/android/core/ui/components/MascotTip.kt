package com.toeicspace.android.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.Spacing

/** Oysteic saying one short thing: the mascot and a speech bubble beside it. */
@Composable
fun MascotTip(
    text: String,
    modifier: Modifier = Modifier,
    @DrawableRes mascotResId: Int = R.drawable.oy2_reading,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        MascotView(mascotResId = mascotResId, size = Dimens.mascotSm, isFloating = false)
        // The square corner points at the mascot.
        val shape = MaterialTheme.shapes.small.copy(bottomStart = CornerSize(Spacing.xs))
        Surface(
            modifier = Modifier.weight(1f),
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(Dimens.strokeThin, CardBorder),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(Spacing.smd),
            )
        }
    }
}

@ThemePreviews
@Composable
private fun MascotTipPreview() {
    PreviewTheme {
        MascotTip(
            text = "Thấy động từ “gửi, nộp, xong” thì thường chọn by.",
            modifier = Modifier.padding(Spacing.md),
        )
    }
}

package com.toeicspace.android.feature.auth.presentation.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.BrandGradientBrush
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.Spacing

private val BarHeight = 10.dp

/** The parts of a form in several steps; bars up to [current] are filled. */
@Composable
internal fun AuthSteps(
    labels: List<String>,
    current: Int,
    modifier: Modifier = Modifier,
) {
    val quiet = LocalToeicColors.current.tint
    val description =
        stringResource(R.string.auth_cd_step, current + 1, labels.size, labels[current])
    Row(
        modifier =
            modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        labels.forEachIndexed { index, label ->
            val isReached = index <= current
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(BarHeight)
                        .background(
                            if (isReached) BrandGradientBrush else SolidColor(quiet),
                            PillShape,
                        ).border(Dimens.strokeThin, CardBorder, PillShape),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isReached) AccentBlue else InkSoft,
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun AuthStepsPreview() {
    PreviewTheme { AuthSteps(labels = listOf("Email", "Mã OTP", "Mật khẩu"), current = 1) }
}

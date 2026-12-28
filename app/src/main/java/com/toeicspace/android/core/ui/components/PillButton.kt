package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.BrandGradientBrush
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceShapes

/**
 * Small text button for the top bar, the size of a [ToeicIconButton] and standing on the same lip.
 * [isPrimary] fills it with the brand gradient.
 */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = LocalToeicColors.current
    ButtonFrame(
        text = text,
        onClick = onClick,
        shape = ToeicSpaceShapes.small,
        background = if (isPrimary) BrandGradientBrush else SolidColor(colors.card),
        contentColor = if (isPrimary) OnHero else colors.accent,
        borderColor = colors.line,
        lipColor = colors.buttonShadow,
        modifier = modifier,
        enabled = enabled,
        minHeight = Dimens.smallKeySize,
        lip = SmallKeyLip,
        contentPadding = PaddingValues(horizontal = Spacing.smd, vertical = Spacing.sm),
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
    )
}

@ThemePreviews
@Composable
private fun PillButtonPreview() {
    PreviewTheme {
        Row(
            modifier = Modifier.padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            PillButton(
                text = stringResource(id = R.string.common_action_skip),
                onClick = {},
                trailingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_chevron_right),
                        contentDescription = null,
                        modifier = Modifier.size(Spacing.md),
                    )
                },
            )
            PillButton(
                text = stringResource(id = R.string.auth_title_sign_in),
                onClick = {},
                isPrimary = true,
            )
        }
    }
}

package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.BrandGradientBrush
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceShapes

/** The main action of a screen or card: the brand gradient, white label, standing on a lip. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = ToeicSpaceShapes.small,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    isDestructive: Boolean = false,
    dense: Boolean = false,
    loadingText: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = LocalToeicColors.current
    ButtonFrame(
        text = if (isLoading && loadingText != null) loadingText else text,
        onClick = onClick,
        shape = shape,
        background = if (isDestructive) HeroBrushes.Coral else BrandGradientBrush,
        contentColor = OnHero,
        borderColor = colors.line,
        lipColor = colors.buttonShadow,
        modifier = modifier,
        enabled = enabled,
        isLoading = isLoading,
        contentPadding =
            PaddingValues(
                horizontal = if (dense) Spacing.sm else Spacing.space18,
                vertical = Spacing.sm,
            ),
        iconGap = if (dense) Spacing.xs else Spacing.sm,
        maxLines = if (dense) 1 else BUTTON_MAX_LINES,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
    )
}

@ThemePreviews
@Composable
private fun PrimaryButtonPreview() {
    PreviewTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            PrimaryButton(
                text = "Chơi tiếp",
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_play),
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSm),
                    )
                },
            )
            PrimaryButton(
                text = "Đăng nhập",
                loadingText = "Đang đăng nhập…",
                isLoading = true,
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
            )
            PrimaryButton(text = "Nộp bài", enabled = false, onClick = {})
        }
    }
}

package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceShapes

/** The second action beside or below a [PrimaryButton]. [compact] suits a button inside a card. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = ToeicSpaceShapes.small,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    compact: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = LocalToeicColors.current
    ButtonFrame(
        text = text,
        onClick = onClick,
        shape = shape,
        background = SolidColor(colors.card),
        contentColor = colors.accent,
        borderColor = colors.line,
        lipColor = colors.shadow,
        modifier = modifier,
        enabled = enabled,
        isLoading = isLoading,
        minHeight = if (compact) Dimens.smallKeySize else Dimens.buttonHeight,
        contentPadding =
            PaddingValues(
                horizontal = if (compact) Spacing.smd else Spacing.space18,
                vertical = Spacing.sm,
            ),
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
    )
}

@ThemePreviews
@Composable
private fun SecondaryButtonPreview() {
    PreviewTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            SecondaryButton(
                text = "Tôi đã có tài khoản",
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
            )
            SecondaryButton(text = "Thử lại", compact = true, onClick = {})
            SecondaryButton(text = "Chưa mở", enabled = false, onClick = {})
        }
    }
}

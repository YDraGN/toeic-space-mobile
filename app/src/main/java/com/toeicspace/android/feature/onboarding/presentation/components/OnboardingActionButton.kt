package com.toeicspace.android.feature.onboarding.presentation.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.theme.Dimens

@Composable
internal fun OnboardingActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PrimaryButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        trailingIcon = {
            Icon(
                painter = painterResource(id = R.drawable.ic_move_right),
                contentDescription = null,
                modifier = Modifier.size(Dimens.iconSm),
            )
        },
    )
}

@ThemePreviews
@Composable
private fun OnboardingActionButtonPreview() {
    PreviewTheme { OnboardingActionButton(text = "Tiếp theo", onClick = {}) }
}

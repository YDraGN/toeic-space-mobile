package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.HintText
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.Spacing

/** An action written as a word in the accent color. */
@Composable
fun TextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = if (enabled) AccentBlue else HintText,
        modifier =
            modifier
                .clip(PillShape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(Spacing.sm),
    )
}

@ThemePreviews
@Composable
private fun TextLinkPreview() {
    PreviewTheme { TextLink(text = "Quên mật khẩu?", onClick = {}) }
}

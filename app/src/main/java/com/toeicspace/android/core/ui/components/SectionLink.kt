package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.Spacing

/** Quiet link at the end of a section header, such as "Tất cả (4)". */
@Composable
fun SectionLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = Spacing.space6),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = LocalToeicColors.current.accent,
        )
    }
}

@ThemePreviews
@Composable
private fun SectionLinkPreview() {
    PreviewTheme { SectionLink(text = "Tất cả (4)", onClick = {}) }
}

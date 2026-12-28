package com.toeicspace.android.feature.vocabulary.presentation.library

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.TaskRow
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.theme.LilacTone

/** The way into "Sổ từ của tôi" from the "Từ vựng" tab. */
@Composable
fun LibraryEntryCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TaskRow(
        title = stringResource(R.string.library_title),
        body = stringResource(R.string.library_body_entry),
        iconRes = R.drawable.ic_book_marked,
        actionText = stringResource(R.string.library_action_open),
        onClick = onClick,
        tone = LilacTone,
        modifier = modifier,
    )
}

@ThemePreviews
@Composable
private fun LibraryEntryCardPreview() {
    PreviewTheme { LibraryEntryCard(onClick = {}) }
}

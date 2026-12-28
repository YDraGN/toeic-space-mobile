package com.toeicspace.android.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.TestTags

/** A feature that has no backend yet: Oysteic in a hard hat and a friendly "coming soon". */
@Composable
fun ComingSoonState(
    modifier: Modifier = Modifier,
    title: String = stringResource(id = R.string.common_label_coming_soon),
    body: String = stringResource(id = R.string.common_msg_coming_soon),
    fullScreen: Boolean = true,
) {
    MascotMessage(
        mascotResId = R.drawable.oy2_maintenance,
        title = title,
        body = body,
        fullScreen = fullScreen,
        modifier = modifier.testTag(TestTags.STATE_COMING_SOON),
    )
}

@ScreenPreviews
@Composable
private fun ComingSoonStatePreview() {
    PreviewTheme { ComingSoonState(title = "Luyện tập") }
}

@ThemePreviews
@Composable
private fun ComingSoonStateInlinePreview() {
    PreviewTheme { ComingSoonState(fullScreen = false) }
}

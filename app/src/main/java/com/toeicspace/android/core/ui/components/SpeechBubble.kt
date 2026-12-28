package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.hardShadow

private val BubbleRadius = 14.dp
private val BubbleShape =
    RoundedCornerShape(
        topStart = BubbleRadius,
        topEnd = BubbleRadius,
        bottomEnd = BubbleRadius,
        bottomStart = 4.dp,
    )

/** What Oysteic says, on a card with one sharp corner towards the mascot. */
@Composable
fun SpeechBubble(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalToeicColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = colors.ink,
        modifier =
            modifier
                .hardShadow(BubbleShape)
                .background(colors.card, BubbleShape)
                .border(Dimens.strokeThin, colors.line, BubbleShape)
                .padding(horizontal = Spacing.smd, vertical = Spacing.sm),
    )
}

@ThemePreviews
@Composable
private fun SpeechBubblePreview() {
    PreviewTheme {
        SpeechBubble(text = "Mình đợi bạn mãi!", modifier = Modifier.padding(Spacing.md))
    }
}

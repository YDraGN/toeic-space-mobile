package com.toeicspace.android.feature.video.presentation.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicProgressBar
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.video.domain.WatchProgress

private val ThumbnailWidth = 128.dp
private const val PERCENT = 100f

/** One video per line: thumbnail, title, [details] under it, the watch progress, then [footer]. */
@Composable
internal fun VideoRow(
    videoId: String,
    title: String,
    thumbnailUrl: String,
    durationSeconds: Int,
    progress: WatchProgress?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    details: @Composable () -> Unit = {},
    footer: (@Composable () -> Unit)? = null,
) {
    ToeicCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(Spacing.smd),
        itemSpacing = Spacing.sm,
        onClick = onClick,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(contentAlignment = Alignment.Center) {
                VideoThumbnail(
                    imageUrl = thumbnailUrl,
                    durationSeconds = durationSeconds,
                    seed = videoId,
                    modifier =
                        Modifier
                            .width(ThumbnailWidth)
                            .border(Dimens.strokeThin, CardBorder, MaterialTheme.shapes.small),
                )
                PlayBadge()
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                details()
                progress?.let { WatchProgressLine(it) }
            }
        }
        footer?.invoke()
    }
}

@Composable
private fun WatchProgressLine(progress: WatchProgress) {
    if (progress.completed) {
        VideoTag(text = stringResource(R.string.video_label_watched), tone = MintTone)
    } else if (progress.percent > 0) {
        Text(
            text = stringResource(R.string.video_label_watched_percent, progress.percent),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ToeicProgressBar(
            progress = (progress.percent / PERCENT).coerceIn(0f, 1f),
            // The line above already says it.
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics { },
        )
    }
}

package com.toeicspace.android.feature.video.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.CourseCoverBrushes
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.VideoBackdrop
import com.toeicspace.android.feature.video.domain.VideoTrack
import kotlin.math.absoluteValue

private const val THUMBNAIL_RATIO = 16f / 9f
private const val PEARL_FRACTION = 0.35f
private const val DURATION_SCRIM_ALPHA = 0.72f
private const val SECONDS_PER_MINUTE = 60
private const val SECONDS_PER_HOUR = 3_600

/** "4:05", or "1:02:30" past an hour; empty when YouTube did not report the length. */
internal fun formatDuration(seconds: Int): String {
    if (seconds <= 0) return ""
    val hours = seconds / SECONDS_PER_HOUR
    val minutes = seconds % SECONDS_PER_HOUR / SECONDS_PER_MINUTE
    val rest = seconds % SECONDS_PER_MINUTE
    return if (hours >
        0
    ) {
        "%d:%02d:%02d".format(hours, minutes, rest)
    } else {
        "%d:%02d".format(minutes, rest)
    }
}

internal val VideoTrack.labelRes: Int
    get() =
        when (this) {
            VideoTrack.EASY -> R.string.video_track_easy
            VideoTrack.MEDIUM -> R.string.video_track_medium
            VideoTrack.HARD -> R.string.video_track_hard
        }

internal val VideoTrack.tone: TagTone
    @Composable @ReadOnlyComposable
    get() =
        when (this) {
            VideoTrack.EASY -> MintTone
            VideoTrack.MEDIUM -> SkyTone
            VideoTrack.HARD -> BlushTone
        }

/** Small pill in a tag tone: the listening track or the CEFR band. */
@Composable
internal fun VideoTag(
    text: String,
    tone: TagTone,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = tone.content,
        maxLines = 1,
        modifier =
            modifier
                .clip(PillShape)
                .background(tone.container)
                .padding(horizontal = Spacing.sm, vertical = Spacing.space2),
    )
}

/**
 * 16:9 YouTube thumbnail over a cover gradient (so a missing image still looks intended), with the length in the
 * corner like YouTube.
 */
@Composable
internal fun VideoThumbnail(
    imageUrl: String,
    durationSeconds: Int,
    seed: String,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.small,
) {
    Box(
        modifier =
            modifier
                .aspectRatio(THUMBNAIL_RATIO)
                .clip(shape)
                .background(
                    CourseCoverBrushes[
                        seed.hashCode().absoluteValue %
                            CourseCoverBrushes.size,
                    ],
                ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_glowing_pearl),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(PEARL_FRACTION),
        )
        if (imageUrl.isNotBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        val duration = formatDuration(durationSeconds)
        if (duration.isNotEmpty()) {
            Text(
                text = duration,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = OnHero,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(Spacing.xs)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(VideoBackdrop.copy(alpha = DURATION_SCRIM_ALPHA))
                        .padding(horizontal = Spacing.xs, vertical = Spacing.space1),
            )
        }
    }
}

/** The track pill of a card, when the video is graded. */
@Composable
internal fun TrackTag(track: VideoTrack) {
    VideoTag(text = stringResource(track.labelRes), tone = track.tone)
}

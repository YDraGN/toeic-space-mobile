package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceShapes

private const val DEFAULT_SKELETON_ROWS = 2
private const val TITLE_FRACTION = 0.7f
private const val DETAIL_FRACTION = 0.45f
private val InlineMascotSize = 48.dp
private val SkeletonTileShape = RoundedCornerShape(12.dp)
private val SkeletonTitleHeight = 14.dp
private val SkeletonDetailHeight = 12.dp

/**
 * First load. A whole screen gets the waiting Oysteic, a short message and a spinner; a section
 * gets the message beside a small Oysteic, over [skeletonRows] blank cards that hold the place of
 * what is coming. Loading the next page of a list passes 0.
 */
@Composable
fun LoadingState(
    modifier: Modifier = Modifier,
    message: String = stringResource(id = R.string.state_loading_title),
    fullScreen: Boolean = true,
    skeletonRows: Int = DEFAULT_SKELETON_ROWS,
) {
    val stateModifier =
        modifier
            .testTag(TestTags.STATE_LOADING)
            .semantics { liveRegion = LiveRegionMode.Polite }
    if (fullScreen) {
        MascotMessage(
            mascotResId = R.drawable.oy2_waiting,
            title = message,
            body = null,
            modifier = stateModifier,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(Dimens.progressMd),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = Spacing.xs,
            )
        }
    } else {
        Column(
            modifier = stateModifier.fillMaxWidth().padding(vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MascotView(
                    mascotResId = R.drawable.oy2_reading,
                    size = InlineMascotSize,
                    isFloating = false,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
            repeat(skeletonRows) { SkeletonRow() }
        }
    }
}

@Composable
private fun SkeletonRow() {
    val colors = LocalToeicColors.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(colors.card, ToeicSpaceShapes.medium)
                .border(Dimens.strokeThin, colors.divider, ToeicSpaceShapes.medium)
                .padding(Spacing.smd),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier.size(Dimens.smallKeySize).background(colors.divider, SkeletonTileShape),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(TITLE_FRACTION)
                        .height(SkeletonTitleHeight)
                        .background(colors.divider, PillShape),
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(DETAIL_FRACTION)
                        .height(SkeletonDetailHeight)
                        .background(colors.divider, PillShape),
            )
        }
    }
}

@ScreenPreviews
@Composable
private fun LoadingStatePreview() {
    PreviewTheme { LoadingState() }
}

@ThemePreviews
@Composable
private fun LoadingStateInlinePreview() {
    PreviewTheme { LoadingState(fullScreen = false) }
}

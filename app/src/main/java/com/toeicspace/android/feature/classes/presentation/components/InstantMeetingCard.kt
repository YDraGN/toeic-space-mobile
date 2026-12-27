package com.toeicspace.android.feature.classes.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.components.HeroButton
import com.toeicspace.android.core.ui.components.HeroCard
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.HeroInks
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.classes.domain.InstantMeeting
import com.toeicspace.android.feature.classes.presentation.detail.InstantMeetingUiState

/**
 * The meeting the teacher has open right now, with a button into its Google Meet room. Without a
 * meeting it is only a line saying the check failed, so a failure is not read as "no meeting".
 */
@Composable
internal fun InstantMeetingCard(
    state: InstantMeetingUiState,
    onJoin: () -> Unit,
    onCheckAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val meeting = state.meeting
    if (meeting == null && state.error == null) return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        if (meeting != null) MeetingHero(meeting = meeting, onJoin = onJoin)
        if (state.cannotOpenLink) {
            Text(
                text = stringResource(R.string.sessions_meet_error_no_app),
                style = AppTextStyles.Caption,
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (state.error != null) {
            CheckFailedRow(isChecking = state.isChecking, onCheckAgain = onCheckAgain)
        }
    }
}

@Composable
private fun MeetingHero(
    meeting: InstantMeeting,
    onJoin: () -> Unit,
) {
    HeroCard(
        brush = HeroBrushes.Green,
        // The card can appear while the student is reading the page.
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                TonePill(text = stringResource(R.string.sessions_label_running), tone = MintTone)
                Text(
                    text = stringResource(R.string.sessions_instant_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
                meeting.startedAt?.let {
                    Text(
                        text =
                            stringResource(
                                R.string.sessions_instant_started,
                                it.sessionTimeText(),
                                it.sessionShortDayText(),
                            ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            MascotView(
                mascotResId = R.drawable.oy2_teamwork,
                size = Dimens.mascotMd,
                isFloating = false,
            )
        }
        if (meeting.joinUrl != null) {
            HeroButton(
                text = stringResource(R.string.sessions_instant_action_join),
                onClick = onJoin,
                contentColor = HeroInks.Green,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_video),
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSm),
                    )
                },
            )
        }
        Text(
            text =
                stringResource(
                    if (meeting.joinUrl != null) {
                        R.string.sessions_instant_hint_app
                    } else {
                        R.string.sessions_instant_no_link
                    },
                ),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CheckFailedRow(
    isChecking: Boolean,
    onCheckAgain: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.sessions_instant_error),
            style = AppTextStyles.Caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onCheckAgain, enabled = !isChecking) {
            Text(text = stringResource(R.string.common_action_retry))
        }
    }
}

internal val PreviewInstantMeeting =
    InstantMeeting(
        id = "m1",
        startedAt = PreviewNow,
        joinUrl = "https://meet.google.com/abc-defg-hij",
    )

@Preview(showBackground = true, backgroundColor = 0xFFE7FAFF, widthDp = 390)
@Composable
private fun InstantMeetingCardPreview() {
    ToeicSpaceTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            listOf(
                InstantMeetingUiState(PreviewInstantMeeting),
                InstantMeetingUiState(PreviewInstantMeeting.copy(joinUrl = null)),
                InstantMeetingUiState(PreviewInstantMeeting, cannotOpenLink = true),
                InstantMeetingUiState(error = AppError.ServerUnreachable),
            ).forEach { InstantMeetingCard(state = it, onJoin = {}, onCheckAgain = {}) }
        }
    }
}

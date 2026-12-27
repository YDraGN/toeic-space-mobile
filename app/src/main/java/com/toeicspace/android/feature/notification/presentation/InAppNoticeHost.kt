package com.toeicspace.android.feature.notification.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.flowWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.notifications.InAppNotice
import com.toeicspace.android.core.notifications.InAppNotices
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.Spacing
import kotlinx.coroutines.delay

/** Long enough to read it and reach for a button; the message stays in the list anyway. */
private const val VISIBLE_MILLIS = 10_000L

/** The latest message from the server as a card over the page, while the app is open. */
@Composable
internal fun InAppNoticeHost(
    onOpenList: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var notice by remember { mutableStateOf<InAppNotice?>(null) }
    // Kept while the card slides out, so it does not go blank on the way.
    var lastNotice by remember { mutableStateOf<InAppNotice?>(null) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        InAppNotices.notices.flowWithLifecycle(lifecycle).collect {
            lastNotice = it
            notice = it
        }
    }
    LaunchedEffect(notice) {
        if (notice == null) return@LaunchedEffect
        delay(VISIBLE_MILLIS)
        notice = null
    }
    AnimatedVisibility(
        visible = notice != null,
        enter = slideInVertically { -it },
        exit = slideOutVertically { -it },
        modifier = modifier,
    ) {
        lastNotice?.let {
            NoticeCard(
                notice = it,
                onCloseClick = { notice = null },
                onOpenClick =
                    onOpenList?.let { open ->
                        {
                            notice = null
                            open()
                        }
                    },
            )
        }
    }
}

@Composable
private fun NoticeCard(
    notice: InAppNotice,
    onCloseClick: () -> Unit,
    onOpenClick: (() -> Unit)?,
) {
    ToeicCard(
        modifier =
            Modifier
                .statusBarsPadding()
                .padding(Spacing.smd)
                .widthIn(max = Dimens.formMaxWidth)
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
        contentPadding = PaddingValues(Spacing.smd),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            MascotView(
                mascotResId = R.drawable.oy2_hello,
                size = Dimens.buttonHeight,
                isFloating = false,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.notification_label_just_now),
                    style = AppTextStyles.Caption,
                    color = AccentBlue,
                )
                Text(
                    text = notice.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = OceanicInk,
                )
                notice.body?.let {
                    Text(text = it, style = MaterialTheme.typography.bodyMedium, color = InkSoft)
                }
            }
            ToeicIconButton(
                onClick = onCloseClick,
                contentDescription = stringResource(R.string.common_action_close),
            ) {
                Icon(painter = painterResource(R.drawable.ic_x), contentDescription = null)
            }
        }
        if (onOpenClick != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.smd)) {
                SecondaryButton(
                    text = stringResource(R.string.notification_action_later),
                    onClick = onCloseClick,
                    modifier = Modifier.weight(1f),
                )
                PrimaryButton(
                    text = stringResource(R.string.notification_action_view),
                    onClick = onOpenClick,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun NoticeCardPreview() {
    PreviewTheme {
        NoticeCard(
            notice = InAppNotice(title = "Lớp bắt đầu lúc 19:00", body = "TOEIC 650 tối T7"),
            onCloseClick = {},
            onOpenClick = {},
        )
    }
}

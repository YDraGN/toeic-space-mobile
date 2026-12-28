package com.toeicspace.android.feature.studytools.presentation.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.AskSheet
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.TextLink
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.feature.notification.presentation.rememberNotificationToggle
import com.toeicspace.android.feature.studytools.domain.PermissionNotice

/** Why the tool cannot do its work fully, and the way to the setting that fixes it. */
@Composable
internal fun PermissionBand(
    notice: PermissionNotice,
    modifier: Modifier = Modifier,
) {
    val toggle = rememberNotificationToggle()
    val context = LocalContext.current
    when (notice) {
        PermissionNotice.NOTIFICATIONS_OFF ->
            NoteBand(
                text = stringResource(R.string.study_body_notifications_off),
                tone = BlushTone,
                modifier = modifier,
                action = {
                    TextLink(
                        text = stringResource(R.string.notification_action_allow),
                        onClick = { toggle.onToggle(true) },
                    )
                },
            )
        PermissionNotice.MAY_BE_LATE ->
            NoteBand(
                text = stringResource(R.string.study_body_may_be_late),
                tone = PeachTone,
                iconRes = R.drawable.ic_clock,
                modifier = modifier,
                action = {
                    TextLink(
                        text = stringResource(R.string.study_action_allow_exact),
                        onClick = context::openExactAlarmSettings,
                    )
                },
            )
    }
}

/** Says why before Android asks; shown while saving a reminder or
 * starting the timer. The page keeps the request itself, since this sheet is gone by its answer. */
@Composable
internal fun NotificationAskSheet(
    title: String,
    body: String,
    onAllow: () -> Unit,
    onLater: () -> Unit,
) {
    AskSheet(
        title = title,
        body = body,
        confirmText = stringResource(R.string.notification_action_allow),
        dismissText = stringResource(R.string.notification_action_later),
        mascotResId = R.drawable.oy2_hello,
        onConfirm = onAllow,
        onDismiss = onLater,
    )
}

private fun Context.openExactAlarmSettings() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    try {
        startActivity(
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:$packageName".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (_: ActivityNotFoundException) {
        // A few phones leave this page out; the alarms stay inexact.
    }
}

@ThemePreviews
@Composable
private fun PermissionBandPreview() {
    PreviewTheme { PermissionBand(notice = PermissionNotice.MAY_BE_LATE) }
}

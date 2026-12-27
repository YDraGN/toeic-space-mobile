package com.toeicspace.android.core.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.Spacing

private val InlineMascotSize = 74.dp

/**
 * A load failed. Pass the [AppError] from the repository straight through: network and server
 * errors get their own mascot and copy (see [toErrorStateContent]).
 *
 * The Retry button shows when [onRetry] is set and retrying can help; for
 * [AppError.Unauthorized] it becomes "Sign in again" when [onSignInClick] is set. Override
 * [title]/[body] for screen-specific copy (e.g. "Chưa tải được khoá học") and add more buttons in
 * [extraActions] (e.g. "Back to catalog" on a 404).
 */
@Composable
fun ErrorState(
    error: AppError,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
    fullScreen: Boolean = true,
    title: String? = null,
    body: String? = null,
    onSignInClick: (() -> Unit)? = null,
    extraActions: @Composable ColumnScope.() -> Unit = {},
) {
    val content = error.toErrorStateContent()
    val actions: @Composable ColumnScope.() -> Unit = {
        ErrorActions(
            action = content.action,
            isNetworkError = error == AppError.Network,
            fullScreen = fullScreen,
            onRetry = onRetry,
            onSignInClick = onSignInClick,
        )
        extraActions()
    }
    if (fullScreen) {
        MascotMessage(
            mascotResId = content.mascotResId,
            title = title ?: stringResource(id = content.titleRes),
            body = body ?: stringResource(id = content.bodyRes),
            framed = true,
            modifier = modifier.testTag(TestTags.STATE_ERROR),
            actions = actions,
        )
    } else {
        InlineError(
            mascotResId = content.mascotResId,
            title = title ?: stringResource(id = content.titleRes),
            body = body ?: stringResource(id = content.bodyRes),
            modifier = modifier.testTag(TestTags.STATE_ERROR),
            actions = actions,
        )
    }
}

/** One part of a page is missing; the rest still works, so this stays small. */
@Composable
private fun InlineError(
    @DrawableRes mascotResId: Int,
    title: String,
    body: String,
    modifier: Modifier,
    actions: @Composable ColumnScope.() -> Unit,
) {
    DashedCard(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MascotView(mascotResId = mascotResId, size = InlineMascotSize, isFloating = false)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = body,
                    style = AppTextStyles.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                actions()
            }
        }
    }
}

/** Retry or sign in, whichever can help; offline also offers the network settings. */
@Composable
private fun ErrorActions(
    action: ErrorAction,
    isNetworkError: Boolean,
    fullScreen: Boolean,
    onRetry: (() -> Unit)?,
    onSignInClick: (() -> Unit)?,
) {
    when {
        action == ErrorAction.RETRY && onRetry != null ->
            if (fullScreen) {
                PrimaryButton(
                    text = stringResource(id = R.string.common_action_retry),
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth().testTag(TestTags.STATE_ACTION_RETRY),
                    leadingIcon = { RetryIcon() },
                )
            } else {
                SecondaryButton(
                    text = stringResource(id = R.string.common_action_retry),
                    onClick = onRetry,
                    compact = true,
                    modifier =
                        Modifier.padding(top = Spacing.xs).testTag(TestTags.STATE_ACTION_RETRY),
                    leadingIcon = { RetryIcon() },
                )
            }
        action == ErrorAction.SIGN_IN && onSignInClick != null ->
            PrimaryButton(
                text = stringResource(id = R.string.state_action_sign_in_again),
                onClick = onSignInClick,
                modifier = Modifier.fillMaxWidth().testTag(TestTags.STATE_ACTION_SIGN_IN),
            )
    }
    if (isNetworkError && fullScreen) {
        val context = LocalContext.current
        SecondaryButton(
            text = stringResource(id = R.string.state_action_network_settings),
            onClick = { context.openNetworkSettings() },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun Context.openNetworkSettings() {
    try {
        startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
    } catch (_: ActivityNotFoundException) {
        // Some locked-down devices hide this page; Retry is still there.
    }
}

@Composable
private fun RetryIcon() {
    Icon(
        painter = painterResource(id = R.drawable.ic_refresh),
        contentDescription = null,
        modifier = Modifier.size(Dimens.iconSm),
    )
}

@ScreenPreviews
@Composable
private fun ErrorStateNetworkPreview() {
    PreviewTheme { ErrorState(error = AppError.Network, onRetry = {}) }
}

@ScreenPreviews
@Composable
private fun ErrorStateServerPreview() {
    PreviewTheme {
        ErrorState(error = AppError.Server(code = null, status = 503), onRetry = {})
    }
}

@ScreenPreviews
@Composable
private fun ErrorStateUnauthorizedPreview() {
    PreviewTheme {
        ErrorState(error = AppError.Unauthorized, onRetry = {}, onSignInClick = {})
    }
}

@ThemePreviews
@Composable
private fun ErrorStateInlinePreview() {
    PreviewTheme {
        ErrorState(error = AppError.ServerUnreachable, onRetry = {}, fullScreen = false)
    }
}

@ThemePreviews
@Composable
private fun ErrorStateNotFoundInlinePreview() {
    PreviewTheme {
        ErrorState(
            error = AppError.Server(code = null, status = 404),
            onRetry = {},
            fullScreen = false,
        ) {
            SecondaryButton(
                text = "Xem khoá học khác",
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

package com.toeicspace.android.feature.notification.presentation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.TextLink
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.Spacing

/** Explains what Oysteic reminds of, before Android shows its own question. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotificationAsk(viewModel: NotificationAskViewModel = hiltViewModel()) {
    val shouldAsk by viewModel.shouldAsk.collectAsStateWithLifecycle()
    val toggle = rememberNotificationToggle()
    if (!shouldAsk || toggle.enabled) return
    ModalBottomSheet(
        onDismissRequest = viewModel::onAnswered,
        containerColor = CardSurface,
    ) {
        AskContent(
            onAllowClick = {
                viewModel.onAnswered()
                toggle.onToggle(true)
            },
            onLaterClick = viewModel::onAnswered,
        )
    }
}

@Composable
private fun AskContent(
    onAllowClick: () -> Unit,
    onLaterClick: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        MascotView(
            mascotResId = R.drawable.oy2_waiting,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Text(
            text = stringResource(R.string.notification_title_ask),
            style = MaterialTheme.typography.headlineMedium,
            color = OceanicInk,
        )
        Text(
            text = stringResource(R.string.notification_body_ask),
            style = MaterialTheme.typography.bodyMedium,
            color = InkSoft,
        )
        AskRow(R.drawable.ic_graduation_cap, R.string.notification_item_session)
        AskRow(R.drawable.ic_file_text, R.string.notification_item_assignment)
        AskRow(R.drawable.ic_notepad, R.string.notification_item_review)
        PrimaryButton(
            text = stringResource(R.string.notification_action_allow),
            onClick = onAllowClick,
            modifier = Modifier.fillMaxWidth(),
        )
        TextLink(
            text = stringResource(R.string.notification_action_later),
            onClick = onLaterClick,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

@Composable
private fun AskRow(
    @DrawableRes iconRes: Int,
    @StringRes textRes: Int,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = AccentBlue,
            modifier = Modifier.size(Dimens.iconSm),
        )
        Text(
            text = stringResource(textRes),
            style = MaterialTheme.typography.titleSmall,
            color = OceanicInk,
        )
    }
}

@ThemePreviews
@Composable
private fun NotificationAskPreview() {
    PreviewTheme { AskContent(onAllowClick = {}, onLaterClick = {}) }
}

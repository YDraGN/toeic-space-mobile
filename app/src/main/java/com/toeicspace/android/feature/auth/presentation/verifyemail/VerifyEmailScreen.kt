package com.toeicspace.android.feature.auth.presentation.verifyemail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.auth.presentation.common.AuthMessageBanner
import com.toeicspace.android.feature.auth.presentation.common.AuthScaffold
import com.toeicspace.android.feature.auth.presentation.common.OtpField
import com.toeicspace.android.feature.auth.presentation.common.OtpSubmitButton
import com.toeicspace.android.feature.auth.presentation.common.ResendOtpRow
import com.toeicspace.android.feature.auth.presentation.common.messageRes

@Composable
internal fun VerifyEmailRoute(
    email: String,
    challengeId: String,
    onBackClick: () -> Unit,
    onVerified: (email: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VerifyEmailViewModel =
        hiltViewModel<VerifyEmailViewModel, VerifyEmailViewModel.Factory>(
            creationCallback = { factory -> factory.create(email, challengeId) },
        ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isVerified) {
        if (!uiState.isVerified) return@LaunchedEffect
        onVerified(uiState.email)
        viewModel.onNavigationHandled()
    }

    VerifyEmailScreen(
        uiState = uiState,
        onOtpChange = viewModel::onOtpChange,
        onSubmit = viewModel::onSubmit,
        onResendClick = viewModel::onResendClick,
        onBackClick = onBackClick,
        modifier = modifier,
    )
}

@Composable
internal fun VerifyEmailScreen(
    uiState: VerifyEmailUiState,
    onOtpChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onResendClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AuthScaffold(
        title = stringResource(id = R.string.auth_title_verify_email),
        subtitle = stringResource(id = R.string.auth_body_verify_email, uiState.email),
        mascotRes = R.drawable.oy2_search,
        onBackClick = onBackClick,
        modifier = modifier,
    ) {
        uiState.noticeMessage?.let {
            AuthMessageBanner(
                text = stringResource(id = it),
                isError = false,
            )
        }
        uiState.errorMessage?.let {
            AuthMessageBanner(
                text = stringResource(id = it),
                isError = true,
            )
        }

        OtpField(
            otp = uiState.otp,
            onOtpChange = onOtpChange,
            onDone = onSubmit,
            enabled = !uiState.isSubmitting,
            errorText = uiState.otpError?.let { stringResource(id = it.messageRes()) },
        )
        OtpSubmitButton(
            text = stringResource(id = R.string.auth_action_verify),
            otp = uiState.otp,
            onClick = onSubmit,
            isLoading = uiState.isSubmitting,
        )
        ResendOtpRow(
            secondsLeft = uiState.resendInSeconds,
            enabled = uiState.canResend,
            onClick = onResendClick,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun VerifyEmailScreenPreview() {
    ToeicSpaceTheme {
        VerifyEmailScreen(
            uiState =
                VerifyEmailUiState(
                    email = "oysteic@toeicspace.vn",
                    challengeId = "",
                    otp = "1234",
                    resendInSeconds = 42,
                ),
            onOtpChange = {},
            onSubmit = {},
            onResendClick = {},
            onBackClick = {},
        )
    }
}

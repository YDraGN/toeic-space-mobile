package com.toeicspace.android.feature.auth.presentation.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.TextLink
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.auth.domain.AuthValidator

private val CellShape = RoundedCornerShape(13.dp)
private val CellMinHeight = 56.dp

/**
 * The code from the e-mail, one box a digit. It is still a single text field, so pasting the whole
 * code and correcting it work as in any other field.
 */
@Composable
internal fun OtpField(
    otp: String,
    onOtpChange: (String) -> Unit,
    onDone: () -> Unit,
    enabled: Boolean,
    errorText: String?,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val label = stringResource(id = R.string.auth_label_otp)
    val errorColor = MaterialTheme.colorScheme.error
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        BasicTextField(
            value = otp,
            onValueChange = onOtpChange,
            enabled = enabled,
            singleLine = true,
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done,
                ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused }
                    .semantics { if (errorText != null) error(errorText) },
            decorationBox = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text(
                        text = label,
                        style = AppTextStyles.Caption,
                        fontWeight = FontWeight.Bold,
                        color = OceanicInk,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        repeat(AuthValidator.OTP_LENGTH) { index ->
                            OtpCell(
                                digit = otp.getOrNull(index),
                                isCurrent = isFocused && index == otp.length,
                                isError = errorText != null,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            },
        )
        if (errorText != null) {
            Text(text = errorText, style = AppTextStyles.HelperText, color = errorColor)
        }
    }
}

@Composable
private fun OtpCell(
    digit: Char?,
    isCurrent: Boolean,
    isError: Boolean,
    modifier: Modifier,
) {
    val border =
        when {
            isError -> MaterialTheme.colorScheme.error
            isCurrent -> AccentBlue
            else -> CardBorder
        }
    Box(
        modifier =
            modifier
                .heightIn(min = CellMinHeight)
                .background(
                    if (digit == null) CardSurface else LocalToeicColors.current.tint,
                    CellShape,
                ).border(Dimens.strokeThin, border, CellShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = digit?.toString().orEmpty(),
            style = MaterialTheme.typography.headlineMedium,
            color = OceanicInk,
        )
    }
}

/** Sends the code; until it is whole the button says what is missing. */
@Composable
internal fun OtpSubmitButton(
    text: String,
    otp: String,
    onClick: () -> Unit,
    isLoading: Boolean,
) {
    val isWhole = otp.length == AuthValidator.OTP_LENGTH
    PrimaryButton(
        text = if (isWhole) text else stringResource(R.string.auth_action_otp_incomplete),
        onClick = onClick,
        enabled = isWhole,
        isLoading = isLoading,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** "Chưa nhận được mã?" with the wait before the next code, then the button that sends it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ResendOtpRow(
    secondsLeft: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier =
            modifier
                .fillMaxWidth()
                .background(LocalToeicColors.current.tint, MaterialTheme.shapes.small)
                .padding(horizontal = Spacing.smd, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.auth_prompt_no_otp),
            style = MaterialTheme.typography.bodyMedium,
            color = OceanicInk,
        )
        if (secondsLeft > 0) {
            Text(
                text = stringResource(R.string.auth_label_resend_otp_in, secondsLeft),
                style = MaterialTheme.typography.titleSmall,
                color = InkSoft,
                modifier = Modifier.padding(vertical = Spacing.sm),
            )
        } else {
            TextLink(
                text = stringResource(R.string.auth_action_resend_otp),
                onClick = onClick,
                enabled = enabled,
            )
        }
    }
}

@ThemePreviews
@Composable
private fun OtpInputPreview() {
    PreviewTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            OtpField(otp = "482", onOtpChange = {}, onDone = {}, enabled = true, errorText = null)
            OtpSubmitButton(text = "Xác thực", otp = "482", onClick = {}, isLoading = false)
            ResendOtpRow(secondsLeft = 48, enabled = false, onClick = {})
        }
    }
}

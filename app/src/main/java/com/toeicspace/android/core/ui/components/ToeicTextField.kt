package com.toeicspace.android.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.Spacing

private const val MULTI_LINE_MIN_LINES = 3
private val FieldMinHeight = 46.dp
private const val DISABLED_FIELD_ALPHA = 0.6f
private val FieldRadius = 13.dp
private val FieldShape = RoundedCornerShape(FieldRadius)
private val LabelGap = 5.dp
private val FocusRing = 3.dp

/**
 * Outlined text field with its label above it. [errorText] replaces [supportingText] when set.
 * With [isPassword] the value is masked and a show/hide toggle is added. [singleLine] false gives a
 * box of a few lines for longer text such as a short bio. [isRequired] adds a red asterisk to the
 * label; forms that use it should say what the asterisk means. [isValid] turns the border green once
 * the value passed its check; an error always wins over it. [testTag] goes on the input itself,
 * so UI tests (Maestro reads it as a resource id) tap and type into the field, not its helper text.
 * While focused, the whole field including the helper text is kept above the keyboard: by default
 * Compose only scrolls the input itself into view, which leaves hints such as the password rules
 * hidden behind it. Hints of their own, such as `PasswordRules`, go in [hints] for the same reason.
 * [leadingIconRes] and [placeholder] hint at what goes in.
 */
@Composable
fun ToeicTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isRequired: Boolean = false,
    errorText: String? = null,
    supportingText: String? = null,
    isPassword: Boolean = false,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    testTag: String? = null,
    isValid: Boolean = false,
    placeholder: String? = null,
    @DrawableRes leadingIconRes: Int? = null,
    hints: (@Composable () -> Unit)? = null,
) {
    val colors = LocalToeicColors.current
    var isPasswordVisible by rememberSaveable { mutableStateOf(false) }
    val helperText = errorText ?: supportingText
    val fieldLabel =
        remember(label, isRequired, colors) {
            buildAnnotatedString {
                append(label)
                if (isRequired) withStyle(SpanStyle(color = colors.error)) { append(" *") }
            }
        }

    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var isFocused by remember { mutableStateOf(false) }
    // Changes on every frame of the keyboard animation; the last run, once it settles, wins.
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(isFocused, imeBottom, helperText) {
        if (!isFocused) return@LaunchedEffect
        // The page takes its new, shorter height in this frame; scroll once it has it.
        withFrameNanos {}
        bringIntoViewRequester.bringIntoView()
    }

    Column(
        modifier =
            modifier
                .bringIntoViewRequester(bringIntoViewRequester)
                .onFocusChanged { isFocused = it.hasFocus },
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .alpha(if (enabled) 1f else DISABLED_FIELD_ALPHA)
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                    .semantics { if (errorText != null) error(errorText) },
            enabled = enabled,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
            cursorBrush = SolidColor(colors.accent),
            singleLine = singleLine,
            minLines = if (singleLine) 1 else MULTI_LINE_MIN_LINES,
            visualTransformation =
                if (isPassword && !isPasswordVisible) {
                    PasswordVisualTransformation()
                } else {
                    VisualTransformation.None
                },
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = if (isPassword) KeyboardType.Password else keyboardType,
                    imeAction = imeAction,
                    autoCorrectEnabled = false,
                ),
            keyboardActions = keyboardActions,
            // The label is part of the field, so a screen reader names the field with it.
            decorationBox = { innerTextField ->
                Column(verticalArrangement = Arrangement.spacedBy(LabelGap)) {
                    FieldLabel(text = fieldLabel)
                    FieldFrame(
                        borderColor =
                            when {
                                errorText != null -> colors.error
                                isValid -> colors.mint.content
                                isFocused -> colors.accent
                                else -> colors.line
                            },
                        ringColor = if (isFocused) colors.sky.container else Color.Transparent,
                        leadingIconRes = leadingIconRes,
                        trailing = {
                            if (isPassword) {
                                PasswordToggle(
                                    isVisible = isPasswordVisible,
                                    onClick = { isPasswordVisible = !isPasswordVisible },
                                )
                            }
                        },
                    ) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.inkSoft,
                            )
                        }
                        innerTextField()
                    }
                }
            },
        )
        if (helperText != null) {
            // Starts at the field's edge, like Google and Material forms, not indented to the text.
            Text(
                text = helperText,
                style = AppTextStyles.HelperText,
                fontStyle = if (errorText != null) FontStyle.Normal else FontStyle.Italic,
                color = if (errorText != null) colors.error else colors.inkSoft,
                modifier = Modifier.padding(start = Spacing.xs, top = Spacing.xs, end = Spacing.xs),
            )
        }
        if (hints != null) {
            Box(modifier = Modifier.padding(top = Spacing.sm)) { hints() }
        }
    }
}

@Composable
private fun FieldLabel(text: AnnotatedString) {
    Text(
        text = text,
        style = AppTextStyles.Caption,
        fontWeight = FontWeight.Bold,
        color = LocalToeicColors.current.ink,
    )
}

/** The outlined box: a soft ring around it while focused, an icon and a [trailing] action in it. */
@Composable
private fun FieldFrame(
    borderColor: Color,
    ringColor: Color,
    @DrawableRes leadingIconRes: Int?,
    trailing: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = LocalToeicColors.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    val ring = FocusRing.toPx()
                    drawRoundRect(
                        color = ringColor,
                        topLeft = Offset(-ring, -ring),
                        size = Size(size.width + ring * 2, size.height + ring * 2),
                        cornerRadius = CornerRadius(FieldRadius.toPx() + ring),
                    )
                }.background(colors.card, FieldShape)
                .border(Dimens.strokeThin, borderColor, FieldShape)
                .heightIn(min = FieldMinHeight)
                .padding(start = Spacing.smd),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIconRes != null) {
            Icon(
                painter = painterResource(id = leadingIconRes),
                contentDescription = null,
                tint = colors.inkSoft,
                modifier = Modifier.size(Dimens.iconSm),
            )
        }
        Box(
            modifier = Modifier.weight(1f).padding(vertical = Spacing.sm),
            contentAlignment = Alignment.TopStart,
        ) {
            content()
        }
        // An empty slot still leaves the gap that keeps the text off the border.
        Box(contentAlignment = Alignment.Center) { trailing() }
    }
}

@Composable
private fun PasswordToggle(
    isVisible: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(Dimens.smallKeySize)
                .clip(FieldShape)
                .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(if (isVisible) R.drawable.ic_eye_off else R.drawable.ic_eye),
            contentDescription =
                stringResource(
                    if (isVisible) {
                        R.string.auth_cd_hide_password
                    } else {
                        R.string.auth_cd_show_password
                    },
                ),
            tint = LocalToeicColors.current.inkSoft,
            modifier = Modifier.size(Dimens.iconSm),
        )
    }
}

@ThemePreviews
@Composable
private fun ToeicTextFieldPreview() {
    PreviewTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            ToeicTextField(
                value = "",
                onValueChange = {},
                label = "Email",
                isRequired = true,
                placeholder = "ban@email.com",
                leadingIconRes = R.drawable.ic_mail,
            )
            ToeicTextField(
                value = "secret",
                onValueChange = {},
                label = "Mật khẩu",
                isPassword = true,
                leadingIconRes = R.drawable.ic_lock,
                errorText = "Mật khẩu cần ít nhất 8 ký tự",
            )
        }
    }
}

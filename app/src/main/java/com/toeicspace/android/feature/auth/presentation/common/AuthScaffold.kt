package com.toeicspace.android.feature.auth.presentation.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.DeepSeaPage
import com.toeicspace.android.core.ui.components.HaloText
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.OnSea
import com.toeicspace.android.core.ui.components.OnSeaHalo
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.TextLink
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceShapes
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme

// Forms stay readable on tablets and in landscape.
private val MaxContentWidth = Dimens.formMaxWidth

private val HeaderMascotSize = 84.dp

/**
 * Shared layout of the auth screens: title and mascot on the sea, then a white form card.
 * [steps] is the progress strip of a form in several parts.
 */
@Composable
internal fun AuthScaffold(
    title: String,
    @DrawableRes mascotRes: Int,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBackClick: (() -> Unit)? = null,
    steps: (@Composable () -> Unit)? = null,
    footer: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    DeepSeaPage(modifier = modifier) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(modifier = Modifier.widthIn(max = MaxContentWidth).fillMaxWidth()) {
                AuthHeader(title = title, mascotRes = mascotRes, onBackClick = onBackClick)
                ToeicCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(Spacing.md),
                ) {
                    steps?.invoke()
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSoft,
                        )
                    }
                    content()
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = footer,
                )
            }
        }
    }
}

/** Back key and title on the water; the mascot sits on the edge of the card below. */
@Composable
private fun AuthHeader(
    title: String,
    @DrawableRes mascotRes: Int,
    onBackClick: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.smd),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        if (onBackClick != null) {
            ToeicIconButton(
                onClick = onBackClick,
                contentDescription = stringResource(id = R.string.common_action_back),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_left),
                    contentDescription = null,
                    tint = OceanicInk,
                )
            }
        }
        HaloText(
            text = title,
            color = OnSea,
            haloColor = OnSeaHalo,
            modifier =
                Modifier
                    .weight(1f)
                    .padding(top = Spacing.sm)
                    .semantics { heading() },
        )
        MascotView(
            mascotResId = mascotRes,
            size = HeaderMascotSize,
            isFloating = false,
            modifier = Modifier.padding(top = Spacing.md),
        )
    }
}

/** Inline message at the top of a form; [isError] switches between error and success colors. */
@Composable
internal fun AuthMessageBanner(
    text: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val containerColor = if (isError) colors.errorContainer else colors.secondaryContainer
    val contentColor = if (isError) colors.onErrorContainer else colors.onSecondaryContainer
    Text(
        text = text,
        style = AppTextStyles.Caption,
        color = contentColor,
        modifier =
            modifier
                .fillMaxWidth()
                .clip(ToeicSpaceShapes.small)
                .background(containerColor)
                .padding(horizontal = Spacing.smd, vertical = Spacing.sm),
    )
}

/** "Prompt? Action" row used under the form, e.g. "Chưa có tài khoản? Đăng ký ngay". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AuthPromptLink(
    prompt: String,
    action: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = prompt,
            style = MaterialTheme.typography.bodyMedium,
            color = OceanicInk,
        )
        TextLink(text = action, onClick = onClick, enabled = enabled)
    }
}

@Composable
internal fun GuestEntryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    SecondaryButton(
        text = stringResource(id = R.string.onboarding_action_continue_as_guest),
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        leadingIcon = {
            Icon(painter = painterResource(id = R.drawable.ic_play), contentDescription = null)
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun AuthScaffoldPreview() {
    ToeicSpaceTheme {
        AuthScaffold(
            title = "Đăng nhập",
            subtitle = "Chào mừng bạn quay lại không gian học!",
            mascotRes = R.drawable.oy2_hello,
            onBackClick = {},
        ) {
            AuthMessageBanner(text = "Email đã được xác thực.", isError = false)
            AuthMessageBanner(text = "Email hoặc mật khẩu chưa đúng", isError = true)
        }
    }
}

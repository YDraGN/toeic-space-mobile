package com.toeicspace.android.feature.onboarding.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.BrandLogoTile
import com.toeicspace.android.core.ui.components.DeepSeaPage
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SpeechBubble
import com.toeicspace.android.core.ui.components.TextLink
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.Spacing

private val LogoHeight = 76.dp
private val MascotSize = 160.dp

/** Last page of the intro: sign up, sign in or look around as a guest. */
@Composable
internal fun OnboardingAuthPage(
    onSignUpClick: () -> Unit,
    onSignInClick: () -> Unit,
    onContinueAsGuestClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    DeepSeaPage(modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                        .padding(Spacing.lg),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BrandLogoTile(height = LogoHeight)
                SpeechBubble(
                    text = stringResource(R.string.onboarding_msg_ready),
                    modifier = Modifier.padding(top = Spacing.xl, bottom = Spacing.sm),
                )
                MascotView(
                    mascotResId = R.drawable.oy2_hello,
                    size = MascotSize,
                    isFloating = false,
                )
                ToeicCard(
                    modifier = Modifier.widthIn(max = Dimens.formMaxWidth).fillMaxWidth(),
                    contentPadding = PaddingValues(Spacing.md),
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_title_ready),
                        style = MaterialTheme.typography.headlineMedium,
                        color = OceanicInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().semantics { heading() },
                    )
                    PrimaryButton(
                        text = stringResource(R.string.onboarding_action_sign_up),
                        onClick = onSignUpClick,
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SecondaryButton(
                        text = stringResource(R.string.onboarding_action_sign_in),
                        onClick = onSignInClick,
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextLink(
                        text = stringResource(R.string.onboarding_action_continue_as_guest),
                        onClick = onContinueAsGuestClick,
                        enabled = enabled,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                    Text(
                        text = stringResource(R.string.onboarding_note_guest),
                        style = AppTextStyles.HelperText,
                        color = InkSoft,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun OnboardingAuthPagePreview() {
    PreviewTheme {
        OnboardingAuthPage(onSignUpClick = {}, onSignInClick = {}, onContinueAsGuestClick = {})
    }
}

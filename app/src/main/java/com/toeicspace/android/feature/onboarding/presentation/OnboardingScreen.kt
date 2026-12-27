package com.toeicspace.android.feature.onboarding.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.BrandLogoTile
import com.toeicspace.android.core.ui.components.PillButton
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.onboarding.presentation.components.OnboardingAuthPage
import com.toeicspace.android.feature.onboarding.presentation.components.OnboardingPagerIndicator
import com.toeicspace.android.feature.onboarding.presentation.components.OnboardingSlidePage
import com.toeicspace.android.feature.onboarding.presentation.model.OnboardingSlide
import com.toeicspace.android.feature.onboarding.presentation.model.OnboardingSlides
import kotlinx.coroutines.launch

/** Height of the bar over the picture: a key and the space around it. */
private val BarHeight = 76.dp

@Composable
internal fun OnboardingRoute(
    onNavigateToSignUp: () -> Unit,
    onNavigateToSignIn: () -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Navigate only after the ViewModel has persisted the onboarding flag.
    LaunchedEffect(uiState.nextStep) {
        when (uiState.nextStep) {
            OnboardingNextStep.SIGN_UP -> onNavigateToSignUp()
            OnboardingNextStep.SIGN_IN -> onNavigateToSignIn()
            OnboardingNextStep.GUEST -> onContinueAsGuest()
            null -> return@LaunchedEffect
        }
        viewModel.onNavigationHandled()
    }

    OnboardingScreen(
        slides = OnboardingSlides,
        isCompleting = uiState.isCompleting,
        onSignUpClick = viewModel::onSignUpClick,
        onSignInClick = viewModel::onSignInClick,
        onContinueAsGuestClick = viewModel::onContinueAsGuestClick,
        modifier = modifier,
    )
}

@Composable
internal fun OnboardingScreen(
    slides: List<OnboardingSlide>,
    isCompleting: Boolean,
    onSignUpClick: () -> Unit,
    onSignInClick: () -> Unit,
    onContinueAsGuestClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Intro slides followed by one auth options page.
    val pageCount = slides.size + 1
    val authPage = pageCount - 1
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val coroutineScope = rememberCoroutineScope()

    val statusBar = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()

    fun goTo(page: Int) {
        coroutineScope.launch { pagerState.animateScrollToPage(page) }
    }

    Box(modifier = modifier.fillMaxSize()) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            val slide = slides.getOrNull(page)
            if (slide == null) {
                OnboardingAuthPage(
                    onSignUpClick = onSignUpClick,
                    onSignInClick = onSignInClick,
                    onContinueAsGuestClick = onContinueAsGuestClick,
                    enabled = !isCompleting,
                )
            } else {
                OnboardingSlidePage(slide = slide, topPadding = statusBar + BarHeight) {
                    OnboardingPagerIndicator(pageCount = slides.size, currentPage = page)
                    NextButton(isLast = page == slides.lastIndex, onClick = { goTo(page + 1) })
                }
            }
        }
        if (pagerState.currentPage < authPage) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                            ),
                        ).padding(horizontal = Spacing.md, vertical = Spacing.smd),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrandLogoTile()
                PillButton(
                    text = stringResource(id = R.string.common_action_skip),
                    onClick = { goTo(authPage) },
                )
            }
        }
    }
}

@Composable
private fun NextButton(
    isLast: Boolean,
    onClick: () -> Unit,
) {
    PrimaryButton(
        text =
            stringResource(
                if (isLast) R.string.onboarding_action_get_started else R.string.common_action_next,
            ),
        onClick = onClick,
        trailingIcon =
            if (isLast) {
                null
            } else {
                {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_chevron_right),
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSm),
                    )
                }
            },
    )
}

@ScreenPreviews
@Composable
private fun OnboardingScreenPreview() {
    PreviewTheme {
        OnboardingScreen(
            slides = OnboardingSlides,
            isCompleting = false,
            onSignUpClick = {},
            onSignInClick = {},
            onContinueAsGuestClick = {},
        )
    }
}

package com.toeicspace.android.feature.splash.presentation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.BrandLogoTile
import com.toeicspace.android.core.ui.components.DeepSeaPage
import com.toeicspace.android.core.ui.components.HaloText
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.OnSea
import com.toeicspace.android.core.ui.components.OnSeaHalo
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.SpeechBubble
import com.toeicspace.android.core.ui.components.ToeicProgressBar
import com.toeicspace.android.core.ui.theme.Spacing

private val LogoHeight = 84.dp
private val MascotSize = 180.dp
private val BarWidth = 250.dp
private const val BAR_START = 0.1f
private const val BAR_END = 0.9f

@Composable
internal fun SplashRoute(
    onNavigateToOnboarding: () -> Unit,
    onNavigateToSignIn: () -> Unit,
    onNavigateToHome: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState) {
        val readyState = uiState as? SplashUiState.Ready ?: return@LaunchedEffect
        when (readyState.startDestination) {
            StartDestination.ONBOARDING -> onNavigateToOnboarding()
            StartDestination.SIGN_IN -> onNavigateToSignIn()
            StartDestination.HOME -> onNavigateToHome()
        }
    }

    SplashScreen(modifier = modifier)
}

@Composable
internal fun SplashScreen(modifier: Modifier = Modifier) {
    DeepSeaPage(modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                        .padding(Spacing.lg),
                verticalArrangement =
                    Arrangement.spacedBy(Spacing.md, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BrandLogoTile(height = LogoHeight)
                SeaText(
                    text = stringResource(id = R.string.splash_subtitle_tagline),
                    style = MaterialTheme.typography.titleMedium,
                )
                SpeechBubble(
                    text = stringResource(id = R.string.splash_msg_mascot),
                    modifier = Modifier.padding(top = Spacing.lg),
                )
                MascotView(mascotResId = R.drawable.oy2_waiting, size = MascotSize)
                LoadingBar(modifier = Modifier.widthIn(max = BarWidth))
                SeaText(
                    text = stringResource(id = R.string.splash_msg_loading),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

@Composable
private fun SeaText(
    text: String,
    style: TextStyle,
) = HaloText(
    text = text,
    style = style.copy(textAlign = TextAlign.Center),
    color = OnSea,
    haloColor = OnSeaHalo,
)

/** How long loading takes is not known, so the pearl only rolls to and fro. */
@Composable
private fun LoadingBar(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "Loading")
    val progress by transition.animateFloat(
        initialValue = BAR_START,
        targetValue = BAR_END,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "Pearl",
    )
    ToeicProgressBar(progress = progress, modifier = modifier.clearAndSetSemantics {})
}

@ScreenPreviews
@Composable
private fun SplashScreenPreview() {
    PreviewTheme { SplashScreen() }
}

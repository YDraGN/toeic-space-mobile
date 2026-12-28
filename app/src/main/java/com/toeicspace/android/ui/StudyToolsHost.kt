package com.toeicspace.android.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.auth.navigation.ForgotPasswordDestination
import com.toeicspace.android.feature.auth.navigation.SignInDestination
import com.toeicspace.android.feature.auth.navigation.SignUpDestination
import com.toeicspace.android.feature.auth.navigation.VerifyEmailDestination
import com.toeicspace.android.feature.exam.navigation.ExamPlayerDestination
import com.toeicspace.android.feature.main.navigation.MainDestination
import com.toeicspace.android.feature.onboarding.navigation.OnboardingDestination
import com.toeicspace.android.feature.splash.navigation.SplashDestination
import com.toeicspace.android.feature.studytools.domain.TimerPhase
import com.toeicspace.android.feature.studytools.navigation.TimerDestination
import com.toeicspace.android.feature.studytools.navigation.navigateToTimer
import com.toeicspace.android.feature.studytools.presentation.open.StudyOpenRequest
import com.toeicspace.android.feature.studytools.presentation.open.StudyOpenViewModel
import com.toeicspace.android.feature.studytools.presentation.timer.MiniTimer
import com.toeicspace.android.feature.studytools.presentation.timer.TimerDone

/**
 * What the study tools show over any page: the running timer, its end and the lesson being opened.
 * An exam paper has its own clock and must not be interrupted, so there the timer stays out of
 * sight; its end waits until the learner has left the paper.
 */
@Composable
internal fun BoxScope.StudyToolsHost(
    navController: NavHostController,
    viewModel: StudyOpenViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val timer by viewModel.timer.collectAsStateWithLifecycle()
    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose {}
    }
    val isInApp = destination.isInApp()
    LaunchedEffect(uiState.request, isInApp) {
        val request = uiState.request
        if (request == null || !isInApp) return@LaunchedEffect
        viewModel.onOpened()
        when (request) {
            StudyOpenRequest.Timer -> navController.navigateToTimer()
            is StudyOpenRequest.Lesson -> navController.openStudyContent(request.content)
        }
    }

    timer?.let { current ->
        when {
            current.phase != TimerPhase.FINISHED ->
                if (destination.showsMiniTimer()) {
                    MiniTimer(timer = current, onClick = { navController.navigateToTimer() })
                }
            isInApp && !destination.isExamPaper() ->
                TimerDone(
                    timer = current,
                    onDone = viewModel::onTimerDone,
                    onStudyMore = viewModel::onStudyMore,
                    onTakeBreak = viewModel::onTakeBreak,
                )
        }
    }
    AnimatedVisibility(
        visible = uiState.isFindingLesson && isInApp,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
    ) { FindingLesson() }
}

/** Past the splash screen, the introduction and signing in. */
private fun NavDestination?.isInApp(): Boolean =
    this != null &&
        !hasRoute<SplashDestination>() &&
        !hasRoute<OnboardingDestination>() &&
        !hasRoute<SignInDestination>() &&
        !hasRoute<SignUpDestination>() &&
        !hasRoute<VerifyEmailDestination>() &&
        !hasRoute<ForgotPasswordDestination>()

private fun NavDestination?.isExamPaper(): Boolean = this?.hasRoute<ExamPlayerDestination>() == true

/** The tabs show the time in their header, the timer page in its ring. */
private fun NavDestination?.showsMiniTimer(): Boolean =
    this != null &&
        isInApp() &&
        !isExamPaper() &&
        !hasRoute<MainDestination>() &&
        !hasRoute<TimerDestination>()

@Composable
private fun FindingLesson() {
    Row(
        modifier =
            Modifier
                .padding(Spacing.lg)
                .background(CardSurface, PillShape)
                .border(Dimens.strokeThin, CardBorder, PillShape)
                .padding(horizontal = Spacing.md, vertical = Spacing.smd)
                .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(
            color = AccentBlue,
            strokeWidth = Dimens.strokeThin,
            modifier = Modifier.size(Dimens.iconSm),
        )
        Text(
            text = stringResource(R.string.study_label_opening),
            style = MaterialTheme.typography.titleSmall,
            color = OceanicInk,
        )
    }
}

@ThemePreviews
@Composable
private fun FindingLessonPreview() {
    PreviewTheme { FindingLesson() }
}

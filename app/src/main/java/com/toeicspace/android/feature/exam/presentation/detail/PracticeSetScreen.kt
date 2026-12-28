package com.toeicspace.android.feature.exam.presentation.detail

import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.components.AskBody
import com.toeicspace.android.core.ui.components.BottomActionBar
import com.toeicspace.android.core.ui.components.DetailScaffold
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.HeroCard
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SheetPage
import com.toeicspace.android.core.ui.components.SignInRequiredState
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.components.ToeicProgressBar
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.components.ToeicSectionHeader
import com.toeicspace.android.core.ui.components.ToeicSheet
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SunlitOnHero
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.exam.domain.PracticeSelection
import com.toeicspace.android.feature.exam.domain.PracticeSet
import com.toeicspace.android.feature.exam.domain.SetProgress
import com.toeicspace.android.feature.exam.domain.ToeicParts
import com.toeicspace.android.feature.exam.presentation.home.previewSets
import com.toeicspace.android.feature.exam.presentation.home.setHeadline

private val HeroBarHeight = 14.dp
private val SelectionMinHeight = 64.dp
private val RadioDot = 7.dp

data class PracticeSetActions(
    val onBackClick: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onContinue: () -> Unit = {},
    val onStart: () -> Unit = {},
    val onSelectionChange: (PracticeSelection) -> Unit = {},
    val onCountChange: (Int?) -> Unit = {},
    val onSignInClick: () -> Unit = {},
    val onSignUpClick: () -> Unit = {},
)

@Composable
fun PracticeSetRoute(
    onBackClick: () -> Unit,
    onOpenAttempt: (attemptId: String) -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
    viewModel: PracticeSetViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose {}
    }
    OpenAttemptEffect(state.openAttemptId, onOpenAttempt, viewModel::onAttemptOpened)
    ErrorSnackbar(state.startError, snackbarHostState, viewModel::onStartErrorShown)
    PracticeSetScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        actions =
            PracticeSetActions(
                onBackClick = onBackClick,
                onRetry = viewModel::onRetry,
                onContinue = viewModel::onContinue,
                onStart = viewModel::onStart,
                onSelectionChange = viewModel::onSelectionChange,
                onCountChange = viewModel::onCountChange,
                onSignInClick = onSignInClick,
                onSignUpClick = onSignUpClick,
            ),
    )
}

/**
 * One practice set: how far the learner is, then what the next round is made of. A round left
 * half done asks to be continued when the page opens, and again before a new one replaces it.
 */
@Composable
internal fun PracticeSetScreen(
    state: PracticeSetUiState,
    actions: PracticeSetActions,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val set = state.set
    val canStart = set != null && state.isSignedIn
    // Which attempt was already asked about, and which one the learner agreed to replace.
    var askedAttemptId by rememberSaveable { mutableStateOf<String?>(null) }
    var droppedAttemptId by rememberSaveable { mutableStateOf<String?>(null) }
    var isAskingBeforeStart by rememberSaveable { mutableStateOf(false) }
    val activeId = state.activeAttemptId
    DetailScaffold(
        scene = ToeicScene.WINDMILL,
        title =
            set?.let { stringResource(R.string.exam_label_part, it.part) + " · " + setHeadline(it) }
                ?: stringResource(R.string.exam_title_set),
        onBackClick = actions.onBackClick,
        snackbarHostState = snackbarHostState,
        compact = set != null,
        bottomBar = {
            if (canStart) {
                BottomActionBar {
                    PrimaryButton(
                        text = startLabel(state),
                        onClick = {
                            if (activeId != null && activeId != droppedAttemptId) {
                                isAskingBeforeStart = true
                            } else {
                                actions.onStart()
                            }
                        },
                        isLoading = state.isStarting,
                        loadingText = stringResource(R.string.exam_label_preparing),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
    ) {
        when {
            state.isLoading && set == null -> LoadingState(fullScreen = false)
            set == null ->
                ErrorState(
                    error = state.error ?: AppError.Unknown,
                    onRetry = actions.onRetry,
                    fullScreen = false,
                )
            else -> {
                SetHero(set = set, progress = state.progress)
                set.description?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OceanicInk,
                    )
                }
                if (state.isSignedIn) {
                    NewSession(state = state, actions = actions)
                } else {
                    SignInRequiredState(
                        title = stringResource(R.string.exam_title_sign_in_to_start),
                        body = stringResource(R.string.exam_body_sign_in_to_practice),
                        onSignUpClick = actions.onSignUpClick,
                        onSignInClick = actions.onSignInClick,
                        fullScreen = false,
                    )
                }
            }
        }
    }
    if (canStart && activeId != null) {
        val isAskingOnOpen = askedAttemptId != activeId && !state.isStarting
        if (isAskingBeforeStart || isAskingOnOpen) {
            val close = {
                askedAttemptId = activeId
                isAskingBeforeStart = false
            }
            ResumeSheet(
                progress = state.activeProgress,
                onContinue = {
                    close()
                    actions.onContinue()
                },
                onStartNew = {
                    val startsNow = isAskingBeforeStart
                    droppedAttemptId = activeId
                    close()
                    // Opened by itself, the page is still there to choose the new round on.
                    if (startsNow) actions.onStart()
                },
                onDismiss = close,
            )
        }
    }
}

@Composable
private fun startLabel(state: PracticeSetUiState): String {
    val mistakes = state.progress?.wrongQuestions ?: 0
    return if (state.selection == PracticeSelection.MISTAKES && mistakes > 0) {
        stringResource(R.string.exam_action_start_mistakes, mistakes)
    } else {
        stringResource(R.string.exam_action_start_practice)
    }
}

/** Reading sets are coral and listening sets blue, like their part labels. */
@Composable
private fun SetHero(
    set: PracticeSet,
    progress: SetProgress?,
) {
    val isListening = ToeicParts.isListening(set.part)
    HeroCard(brush = if (isListening) HeroBrushes.Blue else HeroBrushes.Coral) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                if (setHeadline(set) != set.title) {
                    Text(text = set.title, style = MaterialTheme.typography.titleMedium)
                }
                if (progress == null) {
                    Text(
                        text =
                            stringResource(R.string.exam_label_questions_short, set.questionCount),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    SetHeroProgress(progress)
                }
            }
            MascotView(
                mascotResId = if (isListening) R.drawable.oy2_listening else R.drawable.oy2_focus,
                size = Dimens.mascotSm,
                isFloating = false,
            )
        }
    }
}

@Composable
private fun SetHeroProgress(progress: SetProgress) {
    Text(
        text =
            stringResource(
                R.string.exam_label_answered_of,
                progress.answeredQuestions,
                progress.totalQuestions,
            ),
        style = MaterialTheme.typography.bodyMedium,
    )
    ToeicProgressBar(
        progress = progress.answeredQuestions.toFloat() / progress.totalQuestions.coerceAtLeast(1),
        brush = SolidColor(SunlitOnHero),
        height = HeroBarHeight,
    )
    Text(
        text =
            stringResource(
                R.string.exam_label_right_wrong,
                progress.correctQuestions,
                progress.wrongQuestions,
            ),
        style = MaterialTheme.typography.titleSmall,
    )
}

/** What the next round is made of, and how long it is. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewSession(
    state: PracticeSetUiState,
    actions: PracticeSetActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        ToeicSectionHeader(
            title = stringResource(R.string.exam_title_new_session),
            iconRes = R.drawable.ic_play,
            tone = PeachTone,
        )
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            PracticeSelection.entries.forEach { selection ->
                SelectionRow(
                    title = stringResource(selection.titleRes()),
                    body = selectionBody(selection, state),
                    selected = selection == state.selection,
                    enabled = selection != PracticeSelection.MISTAKES || state.canPracticeMistakes,
                    onClick = { actions.onSelectionChange(selection) },
                )
            }
        }
    }
    if (state.usesCount) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                text = stringResource(R.string.exam_label_session_size),
                style = MaterialTheme.typography.labelLarge,
                color = OceanicInk,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                PracticeCounts.forEach { count ->
                    ToeicFilterChip(
                        text =
                            count?.let { stringResource(R.string.exam_label_questions_count, it) }
                                ?: stringResource(R.string.exam_label_all_questions),
                        selected = count == state.count,
                        onClick = { actions.onCountChange(count) },
                    )
                }
            }
        }
    }
}

@StringRes
private fun PracticeSelection.titleRes(): Int =
    when (this) {
        PracticeSelection.CONTINUE -> R.string.exam_selection_continue
        PracticeSelection.RANDOM -> R.string.exam_selection_random
        PracticeSelection.MISTAKES -> R.string.exam_selection_mistakes
        PracticeSelection.ALL -> R.string.exam_selection_all
    }

@Composable
private fun selectionBody(
    selection: PracticeSelection,
    state: PracticeSetUiState,
): String {
    val unanswered = state.unansweredCount ?: 0
    val mistakes = state.progress?.wrongQuestions ?: 0
    return when (selection) {
        PracticeSelection.CONTINUE ->
            if (unanswered > 0) {
                stringResource(R.string.exam_selection_continue_count, unanswered)
            } else {
                stringResource(R.string.exam_selection_continue_body)
            }
        PracticeSelection.RANDOM -> stringResource(R.string.exam_selection_random_body)
        PracticeSelection.MISTAKES ->
            if (mistakes > 0) {
                stringResource(R.string.exam_selection_mistakes_count, mistakes)
            } else {
                stringResource(R.string.exam_selection_mistakes_none)
            }
        PracticeSelection.ALL ->
            stringResource(R.string.exam_selection_all_count, state.set?.questionCount ?: 0)
    }
}

@Composable
private fun SelectionRow(
    title: String,
    body: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.small
    val edge = if (selected) AccentBlue else CardBorder
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = SelectionMinHeight)
                .clip(shape)
                .background(if (selected) QuietFill else CardSurface)
                .border(Dimens.strokeThin, edge, shape)
                .selectable(
                    selected = selected,
                    enabled = enabled,
                    role = Role.RadioButton,
                    onClick = onClick,
                ).padding(horizontal = Spacing.smd, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(Dimens.iconMd)
                    .border(if (selected) RadioDot else Dimens.strokeThin, edge, CircleShape),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) OceanicInk else InkSoft,
            )
            Text(text = body, style = MaterialTheme.typography.bodyMedium, color = InkSoft)
        }
    }
}

/** A round is waiting: go on with it, or let it go for a new one. */
@Composable
private fun ResumeSheet(
    progress: ActiveSetProgress?,
    onContinue: () -> Unit,
    onStartNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    ToeicSheet(onDismiss = onDismiss, mascotResId = R.drawable.oy2_determined) {
        ResumeBody(progress = progress, onContinue = onContinue, onStartNew = onStartNew)
    }
}

@Composable
private fun ResumeBody(
    progress: ActiveSetProgress?,
    onContinue: () -> Unit,
    onStartNew: () -> Unit,
) {
    AskBody(
        title = stringResource(R.string.exam_title_active),
        body =
            progress?.let {
                stringResource(R.string.exam_body_active_set_count, it.answered, it.total)
            } ?: stringResource(R.string.exam_body_active_set),
    )
    PrimaryButton(
        text =
            progress?.let { stringResource(R.string.exam_action_continue_at, it.nextQuestion) }
                ?: stringResource(R.string.exam_action_continue),
        onClick = onContinue,
        modifier = Modifier.fillMaxWidth(),
    )
    SecondaryButton(
        text = stringResource(R.string.exam_action_drop_and_start),
        onClick = onStartNew,
        modifier = Modifier.fillMaxWidth(),
    )
}

// ---- Previews ----

@ScreenPreviews
@Composable
private fun PracticeSetPreview() {
    PreviewTheme {
        PracticeSetScreen(
            state =
                PracticeSetUiState(
                    isLoading = false,
                    set = previewSets().first(),
                    isSignedIn = true,
                    progress = SetProgress("s1", 60, 48, 39, 9, null),
                    selection = PracticeSelection.MISTAKES,
                ),
            actions = PracticeSetActions(),
        )
    }
}

@ThemePreviews
@Composable
private fun ResumeSheetPreview() {
    PreviewTheme {
        SheetPage(mascotResId = R.drawable.oy2_determined) {
            ResumeBody(
                progress = ActiveSetProgress(answered = 6, total = 10, nextQuestion = 7),
                onContinue = {},
                onStartNew = {},
            )
        }
    }
}

@Preview(name = "Set · guest · tablet", widthDp = 1024, heightDp = 800)
@Composable
private fun PracticeSetGuestPreview() {
    ToeicSpaceTheme {
        PracticeSetScreen(
            state = PracticeSetUiState(isLoading = false, set = previewSets()[1]),
            actions = PracticeSetActions(),
        )
    }
}

@Preview(name = "Set · loading", widthDp = 390, heightDp = 600)
@Composable
private fun PracticeSetLoadingPreview() {
    ToeicSpaceTheme {
        PracticeSetScreen(
            state = PracticeSetUiState(),
            actions = PracticeSetActions(),
        )
    }
}

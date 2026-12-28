package com.toeicspace.android.feature.grammar.presentation.mistakes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.HeroCard
import com.toeicspace.android.core.ui.components.IconTile
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.ScrollToTopButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SignInRequiredState
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicSectionHeader
import com.toeicspace.android.core.ui.components.ToneLabel
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SubtleBorder
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.grammar.domain.MistakeGroup
import com.toeicspace.android.feature.grammar.domain.MistakeQuestion
import com.toeicspace.android.feature.grammar.domain.TrapStat
import com.toeicspace.android.feature.grammar.presentation.components.GrammarBackground
import com.toeicspace.android.feature.grammar.presentation.components.GrammarErrorState
import com.toeicspace.android.feature.grammar.presentation.components.GrammarTopBar

private val ContentMaxWidth = 960.dp

data class GrammarMistakesActions(
    val onBackClick: () -> Unit,
    val onPracticeUnit: (String) -> Unit,
    val onSignInClick: () -> Unit,
    val onSignUpClick: () -> Unit,
    val onRetry: () -> Unit,
)

@Composable
internal fun GrammarMistakesRoute(
    onBackClick: () -> Unit,
    onPracticeUnit: (String) -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
    viewModel: GrammarMistakesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Questions fixed in a round leave the book, so it is read again when the screen returns.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    GrammarMistakesScreen(
        state = state,
        actions =
            GrammarMistakesActions(
                onBackClick,
                onPracticeUnit,
                onSignInClick,
                onSignUpClick,
                viewModel::onRetry,
            ),
    )
}

/** Traps first, then each unit with mistakes left; one column on phones, two on tablets. */
@Composable
internal fun GrammarMistakesScreen(
    state: GrammarMistakesUiState,
    actions: GrammarMistakesActions,
    modifier: Modifier = Modifier,
    windowWidth: WindowWidth = currentWindowWidth(),
) {
    GrammarBackground(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                GrammarTopBar(
                    title = stringResource(R.string.grammar_title_mistakes),
                    onBackClick = actions.onBackClick,
                )
            },
        ) { innerPadding ->
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(
                            innerPadding,
                        ).consumeWindowInsets(innerPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                val error = state.error
                when {
                    !state.isSignedIn && !state.isLoading ->
                        SignInRequiredState(
                            onSignUpClick = actions.onSignUpClick,
                            onSignInClick = actions.onSignInClick,
                            title = stringResource(R.string.grammar_title_mistakes_guest),
                            body = stringResource(R.string.grammar_body_mistakes_guest),
                        )
                    state.isLoading -> LoadingState()
                    error != null -> GrammarErrorState(error = error, onRetry = actions.onRetry)
                    state.isEmpty ->
                        EmptyState(
                            title = stringResource(R.string.grammar_title_mistakes_empty),
                            body = stringResource(R.string.grammar_body_mistakes_empty),
                            mascotResId = R.drawable.oy2_success,
                        )
                    else ->
                        MistakesList(
                            state,
                            actions,
                            columns = if (windowWidth.isAtLeastMedium) 2 else 1,
                        )
                }
            }
        }
    }
}

@Composable
private fun BoxScope.MistakesList(
    state: GrammarMistakesUiState,
    actions: GrammarMistakesActions,
    columns: Int,
) {
    val gridState = rememberLazyGridState()
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(columns),
        modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxSize(),
        contentPadding = PaddingValues(Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        item(key = "hero", span = { GridItemSpan(maxLineSpan) }) {
            MistakesHero(count = state.groups.sumOf { it.questions.size })
        }
        if (state.traps.isNotEmpty()) {
            item(key = "traps", span = { GridItemSpan(maxLineSpan) }) { TrapsCard(state.traps) }
        }
        item(key = "groups-title", span = { GridItemSpan(maxLineSpan) }) {
            ToeicSectionHeader(
                title = stringResource(R.string.grammar_section_mistakes_by_unit),
                iconRes = R.drawable.ic_book_open,
                tone = LilacTone,
            )
        }
        if (columns == 1) {
            item(key = "groups") {
                ToeicCard(modifier = Modifier.fillMaxWidth(), itemSpacing = Spacing.smd) {
                    state.groups.forEachIndexed { index, group ->
                        if (index > 0) HorizontalDivider(color = SubtleBorder)
                        MistakeGroupRow(group = group, onPractice = actions.onPracticeUnit)
                    }
                }
            }
        } else {
            items(state.groups, key = { it.unitCode }) { group ->
                ToeicCard(modifier = Modifier.fillMaxWidth()) {
                    MistakeGroupRow(group = group, onPractice = actions.onPracticeUnit)
                }
            }
        }
    }
    ScrollToTopButton(state = gridState)
}

@Composable
private fun MistakesHero(count: Int) {
    HeroCard(brush = HeroBrushes.Coral, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.grammar_title_mistakes_waiting, count),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = stringResource(R.string.grammar_body_mistakes_waiting),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            MascotView(mascotResId = R.drawable.oy2_focus, size = Dimens.mascotSm)
        }
    }
}

@Composable
private fun TrapsCard(traps: List<TrapStat>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        ToeicSectionHeader(
            title = stringResource(R.string.grammar_label_traps_top),
            iconRes = R.drawable.ic_target,
            tone = BlushTone,
        )
        ToeicCard(modifier = Modifier.fillMaxWidth(), itemSpacing = Spacing.smd) {
            traps.forEach { trap ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.Top,
                ) {
                    ToneLabel(text = trap.unitCode, tone = PeachTone)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = trap.description,
                            style = AppTextStyles.ReadingBody,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text =
                                stringResource(
                                    R.string.grammar_label_trap_count,
                                    trap.wrongCount,
                                    trap.questionCount,
                                ),
                            style = AppTextStyles.Caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MistakeGroupRow(
    group: MistakeGroup,
    onPractice: (unitCode: String) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(iconRes = R.drawable.ic_book_open, tone = LilacTone)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text =
                    stringResource(
                        R.string.grammar_label_joined,
                        group.unitCode,
                        group.unitTitle,
                    ),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.grammar_label_mistake_count, group.questions.size),
                style = AppTextStyles.Caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SecondaryButton(
            text = stringResource(R.string.grammar_action_practice_mistakes),
            onClick = { onPractice(group.unitCode) },
            compact = true,
        )
    }
}

// ---- Previews ----

private val PreviewActions = GrammarMistakesActions({}, {}, {}, {}, {})

private val PreviewState =
    GrammarMistakesUiState(
        isLoading = false,
        isSignedIn = true,
        groups =
            listOf(
                MistakeGroup(
                    "CĐ01.1",
                    "Thành phần của câu",
                    "01",
                    listOf(MistakeQuestion("cd01-qc-1-01", "qc-1", 2, "01", null)),
                ),
                MistakeGroup(
                    "CĐ04.2",
                    "Danh từ đếm được",
                    "04",
                    listOf(MistakeQuestion("cd04-mt-03", "mt", 1, "04", null)),
                ),
            ),
        traps =
            listOf(
                TrapStat("CĐ01.1#1", "Chọn V-ing cho chỗ trống ngay sau chủ ngữ.", "CĐ01.1", 3, 2),
            ),
    )

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun GrammarMistakesPhonePreview() {
    ToeicSpaceTheme {
        GrammarMistakesScreen(PreviewState, PreviewActions, windowWidth = WindowWidth.COMPACT)
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun GrammarMistakesTabletPreview() {
    ToeicSpaceTheme {
        GrammarMistakesScreen(PreviewState, PreviewActions, windowWidth = WindowWidth.EXPANDED)
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun GrammarMistakesEmptyPreview() {
    ToeicSpaceTheme {
        GrammarMistakesScreen(
            GrammarMistakesUiState(isLoading = false, isSignedIn = true),
            PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun GrammarMistakesGuestPreview() {
    ToeicSpaceTheme {
        GrammarMistakesScreen(
            GrammarMistakesUiState(isLoading = false),
            PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun GrammarMistakesLoadingPreview() {
    ToeicSpaceTheme {
        GrammarMistakesScreen(
            GrammarMistakesUiState(isSignedIn = true),
            PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun GrammarMistakesErrorPreview() {
    ToeicSpaceTheme {
        GrammarMistakesScreen(
            GrammarMistakesUiState(
                isLoading = false,
                isSignedIn = true,
                error = AppError.ServerUnreachable,
            ),
            PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

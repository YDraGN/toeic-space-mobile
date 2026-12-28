package com.toeicspace.android.feature.vocabulary.presentation.set

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.BottomActionBar
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.ScrollToTopButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicSnackbarHost
import com.toeicspace.android.core.ui.components.ToeicSnackbarTone
import com.toeicspace.android.core.ui.components.ToneLabel
import com.toeicspace.android.core.ui.components.pageBackground
import com.toeicspace.android.core.ui.components.showSnackbar
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.TagTones
import com.toeicspace.android.feature.vocabulary.domain.FlashcardMark
import com.toeicspace.android.feature.vocabulary.domain.PartOfSpeech
import com.toeicspace.android.feature.vocabulary.domain.VocabularySetDetail
import com.toeicspace.android.feature.vocabulary.domain.VocabularyWord
import com.toeicspace.android.feature.vocabulary.presentation.components.VocabErrorState
import com.toeicspace.android.feature.vocabulary.presentation.components.VocabularyTopBar
import com.toeicspace.android.feature.vocabulary.presentation.components.WordLine
import com.toeicspace.android.feature.vocabulary.presentation.components.WordSpeaker
import com.toeicspace.android.feature.vocabulary.presentation.components.labelRes
import com.toeicspace.android.feature.vocabulary.presentation.components.rememberWordSpeaker
import com.toeicspace.android.feature.vocabulary.presentation.save.SaveWordButton
import com.toeicspace.android.feature.vocabulary.presentation.save.SaveWordSignInSheet

private val MinWordCardWidth = 300.dp

data class VocabularySetActions(
    val onBackClick: () -> Unit,
    val onRetry: () -> Unit,
    /** Opens the flashcards on the card at the given index. */
    val onStudyClick: (setId: String, startIndex: Int) -> Unit,
    val onOpenSet: (setId: String) -> Unit,
    val onToggleSave: (wordId: String) -> Unit = {},
    val onSaveFailedShown: () -> Unit = {},
)

@Composable
internal fun VocabularySetRoute(
    onBackClick: () -> Unit,
    onStudyClick: (setId: String, startIndex: Int) -> Unit,
    onOpenSet: (setId: String) -> Unit,
    onSignUpClick: () -> Unit,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VocabularySetViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    VocabularySetScreen(
        state = state,
        actions =
            VocabularySetActions(
                onBackClick = onBackClick,
                onRetry = viewModel::onRetry,
                onStudyClick = onStudyClick,
                onOpenSet = onOpenSet,
                onToggleSave = viewModel::onToggleSave,
                onSaveFailedShown = viewModel::onSaveFailedShown,
            ),
        speaker = rememberWordSpeaker(),
        modifier = modifier,
    )
    if (state.isAskingToSignIn) {
        SaveWordSignInSheet(
            onSignUpClick = onSignUpClick,
            onSignInClick = onSignInClick,
            onDismiss = viewModel::onSignInAnswered,
        )
    }
}

/**
 * Every word of one set with its meaning, and the way into the flashcards: a button pinned at the
 * bottom, or tapping a word to start on it. Wider windows lay the words out in columns.
 */
@Composable
internal fun VocabularySetScreen(
    state: VocabularySetUiState,
    actions: VocabularySetActions,
    speaker: WordSpeaker,
    modifier: Modifier = Modifier,
    windowWidth: WindowWidth = currentWindowWidth(),
) {
    val set = state.set
    val snackbarHostState = remember { SnackbarHostState() }
    val saveFailedText = stringResource(R.string.library_msg_action_failed)
    LaunchedEffect(state.saveFailed) {
        if (!state.saveFailed) return@LaunchedEffect
        snackbarHostState.showSnackbar(saveFailedText, ToeicSnackbarTone.ERROR)
        actions.onSaveFailedShown()
    }
    Scaffold(
        snackbarHost = { ToeicSnackbarHost(snackbarHostState) },
        modifier = modifier.pageBackground(),
        containerColor = Color.Transparent,
        topBar = {
            VocabularyTopBar(
                title = setTitle(set),
                onBackClick = actions.onBackClick,
            )
        },
        bottomBar = {
            if (set != null && set.words.isNotEmpty()) {
                StudyBar(onStudyClick = { actions.onStudyClick(set.id, 0) })
            }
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
                set != null && set.words.isEmpty() ->
                    EmptyState(
                        title = stringResource(R.string.vocab_title_empty_set),
                        body = stringResource(R.string.vocab_body_empty_set),
                    )
                set != null -> WordList(set, state, actions, speaker, windowWidth)
                state.isLoading -> LoadingState()
                error != null -> VocabErrorState(error = error, onRetry = actions.onRetry)
            }
        }
    }
}

/** "Bài 01 - Chặng Về đích": every stage has a "Bài 01", so the lesson alone does not say which. */
@Composable
private fun setTitle(set: VocabularySetDetail?): String =
    when {
        set == null -> stringResource(R.string.vocab_title_set)
        set.stageTitle.isBlank() -> set.title
        else -> stringResource(R.string.vocab_title_set_in_stage, set.title, set.stageTitle)
    }

@Composable
private fun BoxScope.WordList(
    set: VocabularySetDetail,
    state: VocabularySetUiState,
    actions: VocabularySetActions,
    speaker: WordSpeaker,
    windowWidth: WindowWidth,
) {
    val horizontal = if (windowWidth.isAtLeastMedium) Spacing.lg else Spacing.md
    val gridState = rememberLazyGridState()
    LazyVerticalGrid(
        state = gridState,
        columns =
            if (windowWidth.isAtLeastMedium) {
                GridCells.Adaptive(
                    MinWordCardWidth,
                )
            } else {
                GridCells.Fixed(1)
            },
        contentPadding = PaddingValues(horizontal = horizontal, vertical = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "summary", span = { GridItemSpan(maxLineSpan) }) {
            SetSummary(set = set, onOpenSet = actions.onOpenSet)
        }
        state.staleError?.let { error ->
            item(key = "offline", span = { GridItemSpan(maxLineSpan) }) {
                OfflineBanner(error = error, onRetry = actions.onRetry)
            }
        }
        itemsIndexed(items = set.words, key = { _, word -> word.id }) { index, word ->
            WordRow(
                word = word,
                mark = state.marks[word.id],
                onClick = { actions.onStudyClick(set.id, index) },
                onSpeak = { speaker.speak(word.headword) },
                isSpeaking = speaker.speaking == word.headword,
                isSaved = state.isSaved(word.id),
                isSaving = word.id in state.savingWordIds,
                onToggleSave = { actions.onToggleSave(word.id) },
            )
        }
    }
    ScrollToTopButton(state = gridState)
}

@Composable
private fun SetSummary(
    set: VocabularySetDetail,
    onOpenSet: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        ToeicCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.vocab_title_words_in_set, set.words.size),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (set.stageTitle.isNotBlank()) {
                        Text(
                            text = set.stageTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Image(
                    painter = painterResource(R.drawable.oy2_reading),
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.mascotSm),
                )
            }
        }
        if (set.previousSetId != null || set.nextSetId != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                set.previousSetId?.let { id ->
                    SecondaryButton(
                        text = stringResource(R.string.vocab_action_previous_set),
                        onClick = { onOpenSet(id) },
                        leadingIcon = {
                            Icon(
                                painterResource(R.drawable.ic_chevron_left),
                                contentDescription = null,
                            )
                        },
                    )
                }
                set.nextSetId?.let { id ->
                    SecondaryButton(
                        text = stringResource(R.string.vocab_action_next_set),
                        onClick = { onOpenSet(id) },
                        trailingIcon = {
                            Icon(
                                painterResource(R.drawable.ic_chevron_right),
                                contentDescription = null,
                            )
                        },
                    )
                }
            }
        }
    }
}

/** Parts of speech keep one tone each, so nouns and verbs can be told apart while scanning. */
@Composable
@ReadOnlyComposable
private fun PartOfSpeech.tone(): TagTone = TagTones[ordinal % TagTones.size]

/** [mark] is null for a word not studied yet, [isSaved] when there is no save button. */
@Composable
private fun WordRow(
    word: VocabularyWord,
    mark: FlashcardMark?,
    onClick: () -> Unit,
    onSpeak: () -> Unit,
    isSpeaking: Boolean,
    isSaved: Boolean?,
    isSaving: Boolean,
    onToggleSave: () -> Unit,
) {
    ToeicCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = Spacing.md, end = Spacing.xs),
        raised = false,
        onClick = onClick,
    ) {
        WordLine(
            headword = word.headword,
            phonetic = word.phonetic,
            meaning = word.meaningVi,
            onSpeak = onSpeak,
            isSpeaking = isSpeaking,
            modifier = Modifier.padding(vertical = Spacing.sm),
            labels = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.space6),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    ToneLabel(
                        text = stringResource(word.partOfSpeech.labelRes()),
                        tone = word.partOfSpeech.tone(),
                    )
                    mark?.let { MarkLabel(mark = it) }
                }
            },
        ) {
            if (isSaved != null) {
                SaveWordButton(
                    headword = word.headword,
                    isSaved = isSaved,
                    onClick = onToggleSave,
                    enabled = !isSaving,
                )
            }
        }
    }
}

/** The same words and colors as on the flashcards. */
@Composable
private fun MarkLabel(mark: FlashcardMark) {
    val isKnown = mark == FlashcardMark.KNOWN
    ToneLabel(
        text =
            stringResource(
                if (isKnown) {
                    R.string.vocab_label_marked_known
                } else {
                    R.string.vocab_label_marked_learning
                },
            ),
        tone = if (isKnown) MintTone else BlushTone,
    )
}

@Composable
private fun StudyBar(onStudyClick: () -> Unit) {
    BottomActionBar {
        PrimaryButton(
            text = stringResource(R.string.vocab_action_study_flashcards),
            onClick = onStudyClick,
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_layers),
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSm),
                )
            },
            modifier = Modifier.weight(1f).testTag(TestTags.VOCAB_STUDY_FLASHCARDS),
        )
    }
}

internal val PreviewWords =
    listOf(
        VocabularyWord(
            id = "w1",
            headword = "agenda",
            phonetic = "/əˈdʒendə/",
            partOfSpeech = PartOfSpeech.NOUN,
            meaningVi = "chương trình nghị sự",
            definitionEn = "a list of matters to be discussed at a meeting",
            example = "The first item on the agenda is the budget.",
            exampleVi = "Mục đầu tiên trong chương trình họp là ngân sách.",
        ),
        VocabularyWord(
            id = "w2",
            headword = "attend",
            phonetic = "/əˈtend/",
            partOfSpeech = PartOfSpeech.VERB,
            meaningVi = "tham dự",
            definitionEn = null,
            example = "All staff must attend the safety training.",
            exampleVi = "Toàn bộ nhân viên phải tham dự buổi tập huấn an toàn.",
        ),
        VocabularyWord(
            id = "w3",
            headword = "punctual",
            phonetic = "/ˈpʌŋktʃuəl/",
            partOfSpeech = PartOfSpeech.ADJECTIVE,
            meaningVi = "đúng giờ",
            definitionEn = null,
            example = null,
            exampleVi = null,
        ),
    )

internal val PreviewSetDetail =
    VocabularySetDetail(
        id = "set1",
        stageId = "s1",
        stageTitle = "Khởi động",
        title = "Bài 01",
        order = 1,
        previousSetId = null,
        nextSetId = "set2",
        words = PreviewWords,
    )

private val PreviewActions =
    VocabularySetActions(onBackClick = {}, onRetry = {}, onStudyClick = { _, _ -> }, onOpenSet = {})

private val PreviewSpeaker = WordSpeaker { }

@ScreenPreviews
@Composable
private fun VocabularySetPhonePreview() {
    PreviewTheme {
        VocabularySetScreen(
            state =
                VocabularySetUiState(
                    isLoading = false,
                    set = PreviewSetDetail,
                    savedWordIds = mapOf("w1" to "s1"),
                    marks =
                        mapOf(
                            "w1" to FlashcardMark.KNOWN,
                            "w2" to FlashcardMark.LEARNING,
                        ),
                ),
            actions = PreviewActions,
            speaker = PreviewSpeaker,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun VocabularySetTabletPreview() {
    PreviewTheme {
        VocabularySetScreen(
            state =
                VocabularySetUiState(
                    isLoading = false,
                    set = PreviewSetDetail,
                    staleError = AppError.Network,
                ),
            actions = PreviewActions,
            speaker = PreviewSpeaker,
            windowWidth = WindowWidth.EXPANDED,
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun VocabularySetLoadingPreview() {
    PreviewTheme {
        VocabularySetScreen(
            state = VocabularySetUiState(),
            actions = PreviewActions,
            speaker = PreviewSpeaker,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun VocabularySetNotFoundPreview() {
    PreviewTheme {
        VocabularySetScreen(
            state =
                VocabularySetUiState(
                    isLoading = false,
                    error = AppError.Server(code = null, status = 404),
                ),
            actions = PreviewActions,
            speaker = PreviewSpeaker,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 900, heightDp = 700)
@Composable
private fun VocabularySetEmptyTabletPreview() {
    PreviewTheme {
        VocabularySetScreen(
            state =
                VocabularySetUiState(
                    isLoading = false,
                    set = PreviewSetDetail.copy(words = emptyList()),
                ),
            actions = PreviewActions,
            speaker = PreviewSpeaker,
            windowWidth = WindowWidth.MEDIUM,
        )
    }
}

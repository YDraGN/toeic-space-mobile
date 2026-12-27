package com.toeicspace.android.feature.vocabulary.presentation.library

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SignInRequiredState
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicSnackbarHost
import com.toeicspace.android.core.ui.components.ToeicTextField
import com.toeicspace.android.core.ui.components.ToneLabel
import com.toeicspace.android.core.ui.components.pageBackground
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.vocabulary.domain.LibraryFilter
import com.toeicspace.android.feature.vocabulary.domain.LibraryFolder
import com.toeicspace.android.feature.vocabulary.domain.LibraryWord
import com.toeicspace.android.feature.vocabulary.domain.ReviewSource
import com.toeicspace.android.feature.vocabulary.domain.VocabularyLibrary
import com.toeicspace.android.feature.vocabulary.domain.WordStatus
import com.toeicspace.android.feature.vocabulary.presentation.components.VocabErrorState
import com.toeicspace.android.feature.vocabulary.presentation.components.VocabularyTopBar
import com.toeicspace.android.feature.vocabulary.presentation.components.WordSpeaker
import com.toeicspace.android.feature.vocabulary.presentation.components.rememberWordSpeaker
import com.toeicspace.android.feature.vocabulary.presentation.set.PreviewWords

internal val LibraryMaxWidth = 720.dp

data class LibraryActions(
    val onBackClick: () -> Unit = {},
    val onAddWordClick: (folderId: String?) -> Unit = {},
    val onStartReview: (source: ReviewSource, folderId: String?) -> Unit = { _, _ -> },
    val onSignInClick: () -> Unit = {},
    val onSignUpClick: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onFilterSelect: (LibraryFilter) -> Unit = {},
    val onQueryChange: (String) -> Unit = {},
    val onLoadMore: () -> Unit = {},
    val onWordClick: (LibraryWord) -> Unit = {},
    val onWordDismiss: () -> Unit = {},
    val onMoveWord: (folderId: String?) -> Unit = {},
    val onNoteSave: (String) -> Unit = {},
    val onSaveMistake: () -> Unit = {},
    val onAiFill: () -> Unit = {},
    val onRemoveWordClick: () -> Unit = {},
    val onCreateFolderClick: () -> Unit = {},
    val onRenameFolderClick: () -> Unit = {},
    val onDeleteFolderClick: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
    val dialog: LibraryDialogActions = LibraryDialogActions(),
)

@Composable
internal fun LibraryRoute(
    onBackClick: () -> Unit,
    onAddWordClick: (folderId: String?) -> Unit,
    onStartReview: (source: ReviewSource, folderId: String?) -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    LibraryScreen(
        state = state,
        actions =
            LibraryActions(
                onBackClick = onBackClick,
                onAddWordClick = onAddWordClick,
                onStartReview = onStartReview,
                onSignInClick = onSignInClick,
                onSignUpClick = onSignUpClick,
                onRetry = viewModel::onRetry,
                onRefresh = viewModel::onRefresh,
                onFilterSelect = viewModel::onFilterSelect,
                onQueryChange = viewModel::onQueryChange,
                onLoadMore = viewModel::onLoadMore,
                onWordClick = viewModel::onWordClick,
                onWordDismiss = viewModel::onWordDismiss,
                onMoveWord = viewModel::onMoveWord,
                onNoteSave = viewModel::onNoteSave,
                onSaveMistake = viewModel::onSaveMistake,
                onAiFill = viewModel::onAiFill,
                onRemoveWordClick = viewModel::onRemoveWordClick,
                onCreateFolderClick = viewModel::onCreateFolderClick,
                onRenameFolderClick = viewModel::onRenameFolderClick,
                onDeleteFolderClick = viewModel::onDeleteFolderClick,
                onMessageShown = viewModel::onMessageShown,
                dialog =
                    LibraryDialogActions(
                        onDismiss = viewModel::onDialogDismiss,
                        onFolderNameSubmit = viewModel::onFolderNameSubmit,
                        onDeleteFolderConfirm = viewModel::onDeleteFolderConfirm,
                        onRemoveWordConfirm = viewModel::onRemoveWordConfirm,
                    ),
            ),
        speaker = rememberWordSpeaker(),
    )
}

/** "Sổ từ của tôi": search, filter chips with counts, the words, and a review of what is listed. */
@Composable
internal fun LibraryScreen(
    state: LibraryUiState,
    actions: LibraryActions,
    speaker: WordSpeaker,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = state.message?.let { stringResource(it.textRes()) }
    LaunchedEffect(state.message) {
        if (messageText == null) return@LaunchedEffect
        snackbarHostState.showSnackbar(messageText)
        actions.onMessageShown()
    }
    val folderId = (state.filter as? LibraryFilter.Folder)?.id
    Scaffold(
        modifier = modifier.pageBackground(),
        containerColor = Color.Transparent,
        snackbarHost = { ToeicSnackbarHost(snackbarHostState) },
        topBar = {
            VocabularyTopBar(
                title = stringResource(R.string.library_title),
                onBackClick = actions.onBackClick,
                trailing = {
                    if (state.isSignedIn == true) {
                        ToeicIconButton(
                            onClick = { actions.onAddWordClick(folderId) },
                            contentDescription = stringResource(R.string.library_action_add_word),
                        ) {
                            Icon(painterResource(R.drawable.ic_plus), contentDescription = null)
                        }
                    }
                },
            )
        },
        bottomBar = { ReviewBar(state = state, actions = actions) },
    ) { innerPadding ->
        Box(
            modifier =
                Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (state.isSignedIn) {
                null -> LoadingState()
                false ->
                    SignInRequiredState(
                        onSignUpClick = actions.onSignUpClick,
                        onSignInClick = actions.onSignInClick,
                        body = stringResource(R.string.library_body_sign_in),
                    )
                true -> LibraryBody(state = state, actions = actions, speaker = speaker)
            }
        }
    }
    state.selected?.let { word ->
        LibraryWordSheet(word = word, state = state, actions = actions, speaker = speaker)
    }
    state.dialog?.let {
        LibraryDialogHost(dialog = it, isSaving = state.isSaving, actions = actions.dialog)
    }
}

@StringRes
private fun LibraryMessage.textRes(): Int =
    when (this) {
        LibraryMessage.ACTION_FAILED -> R.string.library_msg_action_failed
        LibraryMessage.WORD_REMOVED -> R.string.library_msg_word_removed
        LibraryMessage.WORD_SAVED -> R.string.library_msg_word_saved
        LibraryMessage.NOTE_SAVED -> R.string.library_msg_note_saved
    }

/** What a review of the current filter studies; unfiled words have no source on the server. */
private fun LibraryFilter.reviewSource(): ReviewSource? =
    when (this) {
        LibraryFilter.All -> ReviewSource.LIBRARY
        LibraryFilter.Mistakes -> ReviewSource.MISTAKES
        is LibraryFilter.Folder -> ReviewSource.FOLDER
        LibraryFilter.Unfiled -> null
    }

@Composable
private fun ReviewBar(
    state: LibraryUiState,
    actions: LibraryActions,
) {
    val source = state.filter.reviewSource() ?: return
    // A review takes the whole filter, not the words a search left on screen.
    if (state.words.isEmpty() || (state.canSearch && state.query.isNotBlank())) return
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Spacing.md, vertical = Spacing.smd),
        contentAlignment = Alignment.Center,
    ) {
        PrimaryButton(
            text = stringResource(R.string.library_action_review),
            onClick = {
                actions.onStartReview(source, (state.filter as? LibraryFilter.Folder)?.id)
            },
            shape = PillShape,
            modifier = Modifier.widthIn(max = LibraryMaxWidth).fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryBody(
    state: LibraryUiState,
    actions: LibraryActions,
    speaker: WordSpeaker,
) {
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = actions.onRefresh,
        modifier = Modifier.widthIn(max = LibraryMaxWidth).fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            item(key = "filters") { Filters(state = state, actions = actions) }
            if (state.canSearch) {
                item(key = "search") {
                    ToeicTextField(
                        value = state.query,
                        onValueChange = actions.onQueryChange,
                        label = stringResource(R.string.library_label_search),
                        imeAction = ImeAction.Search,
                        modifier = Modifier.padding(horizontal = Spacing.md),
                    )
                }
            }
            if (state.selectedFolder != null) {
                item(key = "folder") { FolderActions(actions = actions) }
            }
            val error = state.error
            when {
                state.words.isEmpty() && state.isLoading ->
                    item(key = "loading") { LoadingState(fullScreen = false) }
                state.words.isEmpty() && error != null ->
                    item(key = "error") {
                        VocabErrorState(
                            error = error,
                            onRetry = actions.onRetry,
                            fullScreen = false,
                            titleRes = R.string.library_title_error,
                        )
                    }
                state.words.isEmpty() ->
                    item(key = "empty") { LibraryEmpty(state = state, actions = actions) }
                else -> {
                    if (error != null) {
                        item(key = "offline") {
                            OfflineBanner(
                                error = error,
                                onRetry = actions.onRefresh,
                                modifier = Modifier.padding(horizontal = Spacing.md),
                            )
                        }
                    }
                    items(items = state.words, key = { it.word.id }) { word ->
                        LibraryWordCard(
                            word = word,
                            onClick = { actions.onWordClick(word) },
                            onSpeak = { speaker.speak(word.word.headword) },
                            modifier = Modifier.padding(horizontal = Spacing.md),
                        )
                    }
                    if (state.hasMore) {
                        item(key = "more-${state.page}") {
                            LoadMore(failed = state.loadMoreFailed, onLoadMore = actions.onLoadMore)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Filters(
    state: LibraryUiState,
    actions: LibraryActions,
) {
    val library = state.library
    LazyRow(
        contentPadding = PaddingValues(horizontal = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "all") {
            ToeicFilterChip(
                text = stringResource(R.string.library_filter_all, library?.total ?: 0),
                selected = state.filter == LibraryFilter.All,
                onClick = { actions.onFilterSelect(LibraryFilter.All) },
            )
        }
        item(key = "mistakes") {
            ToeicFilterChip(
                text = stringResource(R.string.library_filter_mistakes, library?.mistakes ?: 0),
                selected = state.filter == LibraryFilter.Mistakes,
                onClick = { actions.onFilterSelect(LibraryFilter.Mistakes) },
            )
        }
        items(items = state.folders, key = { it.id }) { folder ->
            ToeicFilterChip(
                text =
                    stringResource(
                        R.string.library_filter_folder,
                        folder.name,
                        folder.wordCount,
                    ),
                selected = state.filter == LibraryFilter.Folder(folder.id),
                onClick = { actions.onFilterSelect(LibraryFilter.Folder(folder.id)) },
            )
        }
        // Without folders everything is unfiled, so the chip would only repeat "all".
        if (state.folders.isNotEmpty()) {
            item(key = "unfiled") {
                ToeicFilterChip(
                    text = stringResource(R.string.library_filter_unfiled, library?.unfiled ?: 0),
                    selected = state.filter == LibraryFilter.Unfiled,
                    onClick = { actions.onFilterSelect(LibraryFilter.Unfiled) },
                )
            }
        }
        item(key = "new") {
            SecondaryButton(
                text = stringResource(R.string.library_action_new_folder),
                onClick = actions.onCreateFolderClick,
                shape = PillShape,
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_plus),
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSm),
                    )
                },
            )
        }
    }
}

@Composable
private fun FolderActions(actions: LibraryActions) {
    Row(
        modifier = Modifier.padding(horizontal = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        SecondaryButton(
            text = stringResource(R.string.library_action_rename_folder),
            onClick = actions.onRenameFolderClick,
            shape = PillShape,
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_pencil),
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSm),
                )
            },
        )
        SecondaryButton(
            text = stringResource(R.string.library_action_delete_folder),
            onClick = actions.onDeleteFolderClick,
            shape = PillShape,
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_trash),
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSm),
                )
            },
        )
    }
}

@Composable
private fun LibraryEmpty(
    state: LibraryUiState,
    actions: LibraryActions,
) {
    when {
        state.filter == LibraryFilter.Mistakes ->
            EmptyState(
                title = stringResource(R.string.library_title_empty_mistakes),
                body = stringResource(R.string.library_body_empty_mistakes),
                mascotResId = R.drawable.oy2_proud,
                fullScreen = false,
            )
        state.query.isNotBlank() ->
            EmptyState(
                title = stringResource(R.string.library_title_empty_search),
                body = stringResource(R.string.library_body_empty_search),
                mascotResId = R.drawable.oy2_search,
                fullScreen = false,
            )
        else ->
            EmptyState(
                title = stringResource(R.string.library_title_empty),
                body = stringResource(R.string.library_body_empty),
                fullScreen = false,
                actionText = stringResource(R.string.library_action_add_word),
                onAction = {
                    actions.onAddWordClick((state.filter as? LibraryFilter.Folder)?.id)
                },
            )
    }
}

/** Loads the next page when it scrolls into view; after a failure it waits for a tap. */
@Composable
private fun LoadMore(
    failed: Boolean,
    onLoadMore: () -> Unit,
) {
    LaunchedEffect(Unit) { if (!failed) onLoadMore() }
    Box(
        modifier = Modifier.fillMaxWidth().padding(Spacing.md),
        contentAlignment = Alignment.Center,
    ) {
        if (failed) {
            SecondaryButton(
                text = stringResource(R.string.common_action_retry),
                onClick = onLoadMore,
                shape = PillShape,
            )
        } else {
            CircularProgressIndicator(
                modifier = Modifier.size(Dimens.progressSm),
                strokeWidth = Dimens.strokeThin,
            )
        }
    }
}

@StringRes
private fun WordStatus.labelRes(): Int =
    when (this) {
        WordStatus.NEW -> R.string.library_status_new
        WordStatus.LEARNING -> R.string.library_status_learning
        WordStatus.MASTERED -> R.string.library_status_mastered
    }

private val WordStatus.tone: TagTone
    @Composable @ReadOnlyComposable
    get() =
        when (this) {
            WordStatus.NEW -> LilacTone
            WordStatus.LEARNING -> SkyTone
            WordStatus.MASTERED -> MintTone
        }

@Composable
internal fun WordStateLabels(word: LibraryWord) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        ToneLabel(text = stringResource(word.status.labelRes()), tone = word.status.tone)
        if (word.isDue) {
            ToneLabel(text = stringResource(R.string.library_label_due), tone = PeachTone)
        }
        if (word.mistakeCount > 0) {
            ToneLabel(
                text = stringResource(R.string.library_label_mistake_count, word.mistakeCount),
                tone = BlushTone,
            )
        }
    }
}

@Composable
private fun LibraryWordCard(
    word: LibraryWord,
    onClick: () -> Unit,
    onSpeak: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    ToeicCard(
        modifier = modifier.fillMaxWidth().testTag(TestTags.LIBRARY_WORD),
        onClick = onClick,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = word.word.headword,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = word.word.meaningVi,
                    style = AppTextStyles.ReadingBody,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ToeicIconButton(
                onClick = onSpeak,
                contentDescription =
                    stringResource(R.string.vocab_cd_play_audio, word.word.headword),
            ) {
                Icon(painter = painterResource(R.drawable.ic_volume), contentDescription = null)
            }
        }
        WordStateLabels(word)
        word.note?.let {
            Text(
                text = it,
                style = AppTextStyles.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal val PreviewLibraryWords =
    listOf(
        LibraryWord(
            PreviewWords[0],
            "s1",
            "f1",
            "Hay gặp ở Part 7",
            status = WordStatus.LEARNING,
            isDue = true,
        ),
        LibraryWord(PreviewWords[1], "s2", isCustom = true),
        LibraryWord(PreviewWords[2], "s3", status = WordStatus.MASTERED),
    )

internal val PreviewLibraryState =
    LibraryUiState(
        isSignedIn = true,
        isLoading = false,
        library =
            VocabularyLibrary(
                total = 3,
                unfiled = 2,
                folders = listOf(LibraryFolder("f1", "Part 7", wordCount = 1)),
                mistakes = 4,
            ),
        words = PreviewLibraryWords,
    )

private val PreviewSpeaker = WordSpeaker { }

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun LibraryPreview() {
    ToeicSpaceTheme { LibraryScreen(PreviewLibraryState, LibraryActions(), PreviewSpeaker) }
}

@Preview(widthDp = 1000, heightDp = 700)
@Composable
private fun LibraryFolderTabletPreview() {
    ToeicSpaceTheme {
        LibraryScreen(
            PreviewLibraryState.copy(filter = LibraryFilter.Folder("f1")),
            LibraryActions(),
            PreviewSpeaker,
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun LibraryEmptyPreview() {
    ToeicSpaceTheme {
        LibraryScreen(
            PreviewLibraryState.copy(words = emptyList()),
            LibraryActions(),
            PreviewSpeaker,
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun LibraryErrorPreview() {
    ToeicSpaceTheme {
        LibraryScreen(
            PreviewLibraryState.copy(words = emptyList(), error = AppError.Network),
            LibraryActions(),
            PreviewSpeaker,
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun LibraryGuestPreview() {
    ToeicSpaceTheme {
        LibraryScreen(LibraryUiState(isSignedIn = false), LibraryActions(), PreviewSpeaker)
    }
}

package com.toeicspace.android.feature.vocabulary.presentation.library

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.toeicspace.android.core.ui.components.BottomActionBar
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.ScrollToTopButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SectionLink
import com.toeicspace.android.core.ui.components.SignInRequiredState
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicSectionHeader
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
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.feature.vocabulary.domain.LibraryFilter
import com.toeicspace.android.feature.vocabulary.domain.LibraryFolder
import com.toeicspace.android.feature.vocabulary.domain.LibraryWord
import com.toeicspace.android.feature.vocabulary.domain.ReviewSource
import com.toeicspace.android.feature.vocabulary.domain.VocabularyLibrary
import com.toeicspace.android.feature.vocabulary.domain.WordOrigin
import com.toeicspace.android.feature.vocabulary.domain.WordStatus
import com.toeicspace.android.feature.vocabulary.presentation.components.VocabErrorState
import com.toeicspace.android.feature.vocabulary.presentation.components.VocabularyTopBar
import com.toeicspace.android.feature.vocabulary.presentation.components.WordLine
import com.toeicspace.android.feature.vocabulary.presentation.components.WordSpeaker
import com.toeicspace.android.feature.vocabulary.presentation.components.rememberWordSpeaker
import com.toeicspace.android.feature.vocabulary.presentation.set.PreviewWords

internal val LibraryMaxWidth = 720.dp

/** Words shown under a heading; the rest is behind its "Tất cả". */
private const val SECTION_PREVIEW_WORDS = 3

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
    val onShuffle: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
    val onWordClick: (LibraryWord) -> Unit = {},
    val onWordDismiss: () -> Unit = {},
    val onMoveWord: (folderId: String?) -> Unit = {},
    val onNoteSave: (String) -> Unit = {},
    val onSaveMistake: () -> Unit = {},
    val onAiFill: () -> Unit = {},
    val onRemoveWordClick: () -> Unit = {},
    val onCreateFolderClick: () -> Unit = {},
    val onFolderMenuClick: () -> Unit = {},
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
                onShuffle = viewModel::onShuffle,
                onLoadMore = viewModel::onLoadMore,
                onWordClick = viewModel::onWordClick,
                onWordDismiss = viewModel::onWordDismiss,
                onMoveWord = viewModel::onMoveWord,
                onNoteSave = viewModel::onNoteSave,
                onSaveMistake = viewModel::onSaveMistake,
                onAiFill = viewModel::onAiFill,
                onRemoveWordClick = viewModel::onRemoveWordClick,
                onCreateFolderClick = viewModel::onCreateFolderClick,
                onFolderMenuClick = viewModel::onFolderMenuClick,
                onMessageShown = viewModel::onMessageShown,
                dialog =
                    LibraryDialogActions(
                        onDismiss = viewModel::onDialogDismiss,
                        onFolderNameSubmit = viewModel::onFolderNameSubmit,
                        onRenameFolderClick = viewModel::onRenameFolderClick,
                        onDeleteFolderClick = viewModel::onDeleteFolderClick,
                        onDeleteFolderConfirm = viewModel::onDeleteFolderConfirm,
                        onRemoveWordConfirm = viewModel::onRemoveWordConfirm,
                    ),
            ),
        speaker = rememberWordSpeaker(),
    )
}

/**
 * "Sổ từ của tôi": search, filter chips and the words, first under a heading for each place they
 * came from, and a review of what is listed. The full list of one heading is a page of its own.
 */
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
    val openOrigin = (state.filter as? LibraryFilter.Origin)?.origin
    val closeOrigin = { actions.onFilterSelect(LibraryFilter.Sections) }
    BackHandler(enabled = openOrigin != null, onBack = closeOrigin)
    Scaffold(
        modifier = modifier.pageBackground(),
        containerColor = Color.Transparent,
        snackbarHost = { ToeicSnackbarHost(snackbarHostState) },
        topBar = {
            VocabularyTopBar(
                title = stringResource(openOrigin?.titleRes ?: R.string.library_title),
                onBackClick = if (openOrigin != null) closeOrigin else actions.onBackClick,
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

/** What a review of the current filter studies; the server cannot pick unfiled words or a section. */
private fun LibraryFilter.reviewSource(): ReviewSource? =
    when (this) {
        LibraryFilter.Sections, LibraryFilter.All -> ReviewSource.LIBRARY
        LibraryFilter.Mistakes -> ReviewSource.MISTAKES
        is LibraryFilter.Folder -> ReviewSource.FOLDER
        LibraryFilter.Unfiled, is LibraryFilter.Origin -> null
    }

@Composable
private fun ReviewBar(
    state: LibraryUiState,
    actions: LibraryActions,
) {
    val source = state.filter.reviewSource() ?: return
    // A review takes the whole filter, not the words a search left on screen.
    if (state.words.isEmpty() || (state.canSearch && state.query.isNotBlank())) return
    BottomActionBar {
        PrimaryButton(
            text = stringResource(R.string.library_action_review),
            onClick = {
                actions.onStartReview(source, (state.filter as? LibraryFilter.Folder)?.id)
            },
            modifier = Modifier.weight(1f),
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
        val listState = rememberLazyListState()
        // Another list, or a new order, starts at the top. Coming back to the page keeps its place.
        val list = "${state.filter} ${state.shuffleSeed}"
        var shownList by rememberSaveable { mutableStateOf(list) }
        LaunchedEffect(list) {
            if (list != shownList) listState.scrollToItem(0)
            shownList = list
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            // At the end of the list the last word stands clear of the key back to the top.
            contentPadding = PaddingValues(top = Spacing.md, bottom = Spacing.xxl + Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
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
            if (state.filter !is LibraryFilter.Origin) {
                item(key = "filters") { Filters(state = state, actions = actions) }
            }
            state.selectedFolder?.let { folder ->
                item(key = "folder") {
                    FolderBar(name = folder.name, onMenuClick = actions.onFolderMenuClick)
                }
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
                    if (state.filter == LibraryFilter.Sections) {
                        state.sections.forEach { sectionItems(it, actions, speaker) }
                    } else {
                        if (state.filter == LibraryFilter.All) {
                            item(key = "shuffle") { ShuffleRow(onShuffle = actions.onShuffle) }
                        }
                        wordItems(state.words, actions, speaker)
                    }
                    if (state.hasMore) {
                        item(key = "more-${state.page}") {
                            LoadMore(failed = state.loadMoreFailed, onLoadMore = actions.onLoadMore)
                        }
                    }
                }
            }
        }
        ScrollToTopButton(state = listState, showsAtOnce = true)
    }
}

private fun LazyListScope.sectionItems(
    section: LibrarySection,
    actions: LibraryActions,
    speaker: WordSpeaker,
) {
    item(key = "section-${section.origin}") {
        ToeicSectionHeader(
            title = stringResource(section.origin.titleRes),
            iconRes = section.origin.iconRes,
            tone = section.origin.tone,
            modifier = Modifier.padding(horizontal = Spacing.md).padding(top = Spacing.sm),
        ) {
            SectionLink(
                text =
                    stringResource(R.string.common_action_see_all_count, section.words.size),
                onClick = { actions.onFilterSelect(LibraryFilter.Origin(section.origin)) },
            )
        }
    }
    wordItems(section.words.take(SECTION_PREVIEW_WORDS), actions, speaker)
}

private fun LazyListScope.wordItems(
    words: List<LibraryWord>,
    actions: LibraryActions,
    speaker: WordSpeaker,
) = items(items = words, key = { it.word.id }) { word ->
    LibraryWordCard(
        word = word,
        onClick = { actions.onWordClick(word) },
        onSpeak = { speaker.speak(word.word.headword) },
        isSpeaking = speaker.speaking == word.word.headword,
        modifier = Modifier.padding(horizontal = Spacing.md),
    )
}

@Composable
private fun ShuffleRow(onShuffle: () -> Unit) {
    Row(
        modifier = Modifier.padding(horizontal = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.library_label_shuffled),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        SecondaryButton(
            text = stringResource(R.string.library_action_shuffle),
            onClick = onShuffle,
            compact = true,
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_shuffle),
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSm),
                )
            },
        )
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
        item(key = "sections") {
            ToeicFilterChip(
                text = stringResource(R.string.library_filter_sections),
                selected = state.filter == LibraryFilter.Sections,
                onClick = { actions.onFilterSelect(LibraryFilter.Sections) },
            )
        }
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
                compact = true,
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

/** The open folder and the way to rename or delete it. */
@Composable
private fun FolderBar(
    name: String,
    onMenuClick: () -> Unit,
) {
    Row(
        modifier = Modifier.padding(horizontal = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        ToeicIconButton(
            onClick = onMenuClick,
            contentDescription = stringResource(R.string.library_cd_folder_menu, name),
        ) {
            Icon(painter = painterResource(R.drawable.ic_ellipsis), contentDescription = null)
        }
    }
}

@Composable
private fun LibraryEmpty(
    state: LibraryUiState,
    actions: LibraryActions,
) {
    val modifier = Modifier.padding(horizontal = Spacing.md)
    when {
        state.filter == LibraryFilter.Mistakes ->
            EmptyState(
                modifier = modifier,
                title = stringResource(R.string.library_title_empty_mistakes),
                body = stringResource(R.string.library_body_empty_mistakes),
                mascotResId = R.drawable.oy2_proud,
                fullScreen = false,
            )
        state.query.isNotBlank() ->
            EmptyState(
                modifier = modifier,
                title = stringResource(R.string.library_title_empty_search),
                body = stringResource(R.string.library_body_empty_search),
                mascotResId = R.drawable.oy2_search,
                fullScreen = false,
            )
        else ->
            EmptyState(
                modifier = modifier,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WordStateLabels(word: LibraryWord) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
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
    isSpeaking: Boolean = false,
) {
    ToeicCard(
        modifier = modifier.fillMaxWidth().testTag(TestTags.LIBRARY_WORD),
        contentPadding = PaddingValues(start = Spacing.md, end = Spacing.xs),
        raised = false,
        onClick = onClick,
    ) {
        WordLine(
            headword = word.word.headword,
            phonetic = word.word.phonetic,
            meaning = word.word.meaningVi,
            onSpeak = onSpeak,
            isSpeaking = isSpeaking,
            modifier = Modifier.padding(vertical = Spacing.sm),
            labels = {
                WordStateLabels(word)
                word.note?.let {
                    Text(
                        text = it,
                        style = AppTextStyles.Caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
        )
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
        LibraryWord(PreviewWords[1], "s2", isCustom = true, origin = WordOrigin.NEWS),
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

@ScreenPreviews
@Composable
private fun LibraryPreview() {
    PreviewTheme { LibraryScreen(PreviewLibraryState, LibraryActions(), PreviewSpeaker) }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun LibraryShuffledPreview() {
    PreviewTheme {
        LibraryScreen(
            PreviewLibraryState.copy(filter = LibraryFilter.All),
            LibraryActions(),
            PreviewSpeaker,
        )
    }
}

@Preview(widthDp = 1000, heightDp = 700)
@Composable
private fun LibraryFolderTabletPreview() {
    PreviewTheme {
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
    PreviewTheme {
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
    PreviewTheme {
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
    PreviewTheme {
        LibraryScreen(LibraryUiState(isSignedIn = false), LibraryActions(), PreviewSpeaker)
    }
}

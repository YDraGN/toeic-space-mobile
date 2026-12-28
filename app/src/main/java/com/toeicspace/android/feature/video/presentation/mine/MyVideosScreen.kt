package com.toeicspace.android.feature.video.presentation.mine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.AskSheet
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ScrollToTopButton
import com.toeicspace.android.core.ui.components.SearchToggleKey
import com.toeicspace.android.core.ui.components.SignInRequiredState
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.components.ToeicSearchField
import com.toeicspace.android.core.ui.components.ToeicTextField
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.video.domain.WatchProgress
import com.toeicspace.android.feature.video.domain.WatchedVideo
import com.toeicspace.android.feature.video.domain.searchWatched
import com.toeicspace.android.feature.video.presentation.components.NoVideoFound
import com.toeicspace.android.feature.video.presentation.components.ProgressMissingNotice
import com.toeicspace.android.feature.video.presentation.components.VideoRow
import com.toeicspace.android.feature.video.presentation.components.VideoScaffold
import kotlinx.coroutines.launch

private val ListMaxWidth = 600.dp

data class MyVideosActions(
    val onBackClick: () -> Unit = {},
    val onVideoClick: (videoId: String, title: String) -> Unit = { _, _ -> },
    val onSignInClick: () -> Unit = {},
    val onSignUpClick: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onTabSelect: (MyVideosTab) -> Unit = {},
    val onLinkChange: (String) -> Unit = {},
    val onLinkSubmit: () -> Unit = {},
    val onShareClick: (WatchedVideo) -> Unit = {},
    val onRemoveClick: (WatchedVideo) -> Unit = {},
    val onDialogConfirm: () -> Unit = {},
    val onDialogDismiss: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

@Composable
internal fun MyVideosRoute(
    onBackClick: () -> Unit,
    onVideoClick: (videoId: String, title: String) -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
    viewModel: MyVideosViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    MyVideosScreen(
        state = state,
        actions =
            MyVideosActions(
                onBackClick = onBackClick,
                onVideoClick = onVideoClick,
                onSignInClick = onSignInClick,
                onSignUpClick = onSignUpClick,
                onRetry = viewModel::onRetry,
                onRefresh = viewModel::onRefresh,
                onTabSelect = viewModel::onTabSelect,
                onLinkChange = viewModel::onLinkChange,
                onLinkSubmit = { viewModel.onLinkSubmit()?.let { onVideoClick(it, "") } },
                onShareClick = viewModel::onShareClick,
                onRemoveClick = viewModel::onRemoveClick,
                onDialogConfirm = viewModel::onDialogConfirm,
                onDialogDismiss = viewModel::onDialogDismiss,
                onMessageShown = viewModel::onMessageShown,
            ),
    )
}

/** "Video của tôi": a box to paste a YouTube link, the videos opened so far, and the ones others share. */
@Composable
internal fun MyVideosScreen(
    state: MyVideosUiState,
    actions: MyVideosActions,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = state.message?.text()
    LaunchedEffect(state.message) {
        if (messageText == null) return@LaunchedEffect
        snackbarHostState.showSnackbar(messageText)
        actions.onMessageShown()
    }
    // Null while the search box is closed.
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    val canSearch = state.mine.isNotEmpty() || state.shared.isNotEmpty()
    VideoScaffold(
        title = stringResource(R.string.video_title_mine),
        onBackClick = actions.onBackClick,
        modifier = modifier,
        snackbarHostState = snackbarHostState,
        actions = {
            if (canSearch) {
                SearchToggleKey(
                    isOpen = query != null,
                    onToggle = { query = if (query == null) "" else null },
                    contentDescription = stringResource(R.string.video_cd_search),
                )
            }
        },
    ) {
        val error = state.error
        when {
            state.isSignedIn == false ->
                SignInRequiredState(
                    onSignUpClick = actions.onSignUpClick,
                    onSignInClick = actions.onSignInClick,
                    title = stringResource(R.string.video_title_sign_in),
                    body = stringResource(R.string.video_body_mine_sign_in),
                )
            state.isLoading -> LoadingState()
            error != null ->
                ErrorState(
                    error = error,
                    onRetry = actions.onRetry,
                    title = stringResource(R.string.video_title_mine_error),
                    onSignInClick = actions.onSignInClick,
                )
            else ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val search = query.takeIf { canSearch }
                    if (search != null) {
                        ToeicSearchField(
                            query = search,
                            onQueryChange = { query = it },
                            placeholder = stringResource(R.string.video_hint_search_mine),
                            autoFocus = true,
                            modifier =
                                Modifier
                                    .widthIn(max = ListMaxWidth)
                                    .fillMaxWidth()
                                    .padding(horizontal = Spacing.md)
                                    .padding(top = Spacing.md),
                        )
                    }
                    VideoLists(state, search, actions)
                }
        }
    }
    state.dialog?.let { ChangeDialog(it, actions) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoLists(
    state: MyVideosUiState,
    query: String?,
    actions: MyVideosActions,
) {
    val videos =
        remember(state.videos, query) { query?.let(state.videos::searchWatched) ?: state.videos }
    val linkFocus = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = actions.onRefresh,
        modifier = Modifier.widthIn(max = ListMaxWidth).fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding =
                PaddingValues(
                    start = Spacing.md,
                    end = Spacing.md,
                    top = Spacing.md,
                    bottom = Spacing.lg,
                ),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            state.refreshError?.let { error ->
                item(key = "stale") { OfflineBanner(error = error, onRetry = actions.onRefresh) }
            }
            if (query == null) {
                item(key = "link") { LinkCard(state, actions, linkFocus) }
            }
            item(key = "tabs") {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    MyVideosTab.entries.forEach { tab ->
                        ToeicFilterChip(
                            text = tab.label(state),
                            selected = tab == state.tab,
                            onClick = { actions.onTabSelect(tab) },
                        )
                    }
                }
            }
            if (state.isProgressMissing && state.videos.isNotEmpty()) {
                item(key = "progress") { ProgressMissingNotice(onRetry = actions.onRefresh) }
            }
            if (state.videos.isEmpty() && query == null) {
                item(key = "empty") {
                    EmptyVideos(
                        tab = state.tab,
                        onAddClick = {
                            scope.launch {
                                // On a short screen the field may be scrolled away.
                                listState.scrollToItem(0)
                                linkFocus.requestFocus()
                            }
                        },
                    )
                }
            }
            if (videos.isEmpty() && query != null) {
                item(key = "not-found") { NoVideoFound() }
            }
            items(videos, key = { it.id }) { video ->
                VideoRow(
                    videoId = video.videoId,
                    title = video.title,
                    thumbnailUrl = video.thumbnailUrl,
                    durationSeconds = video.durationSeconds,
                    progress = state.progress[video.videoId],
                    onClick = { actions.onVideoClick(video.videoId, video.title) },
                    modifier = Modifier.testTag(TestTags.VIDEO_CARD),
                    details = { if (state.tab == MyVideosTab.SHARED) SharerLine(video) },
                    footer =
                        if (state.tab == MyVideosTab.MINE) {
                            { MineFooter(video, isSaving = video.id in state.saving, actions) }
                        } else {
                            null
                        },
                )
            }
        }
        ScrollToTopButton(state = listState)
    }
}

@Composable
private fun LinkCard(
    state: MyVideosUiState,
    actions: MyVideosActions,
    focusRequester: FocusRequester,
) {
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        ToeicTextField(
            value = state.link,
            onValueChange = actions.onLinkChange,
            label = stringResource(R.string.video_label_link),
            modifier = Modifier.focusRequester(focusRequester),
            errorText =
                stringResource(R.string.video_error_link).takeIf { state.isLinkInvalid },
            supportingText = stringResource(R.string.video_hint_link),
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Go,
            keyboardActions =
                KeyboardActions(onGo = { if (state.link.isNotBlank()) actions.onLinkSubmit() }),
            testTag = TestTags.VIDEO_LINK_FIELD,
        )
        PrimaryButton(
            text = stringResource(R.string.video_action_open_link),
            onClick = actions.onLinkSubmit,
            enabled = state.link.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun EmptyVideos(
    tab: MyVideosTab,
    onAddClick: () -> Unit,
) {
    when (tab) {
        MyVideosTab.MINE ->
            EmptyState(
                title = stringResource(R.string.video_title_mine_empty),
                body = stringResource(R.string.video_body_mine_empty),
                fullScreen = false,
                actionText = stringResource(R.string.video_action_paste_link),
                onAction = onAddClick,
            )
        MyVideosTab.SHARED ->
            EmptyState(
                title = stringResource(R.string.video_title_shared_empty),
                body = stringResource(R.string.video_body_shared_empty),
                fullScreen = false,
            )
    }
}

@Composable
private fun SharerLine(video: WatchedVideo) {
    Text(
        text =
            if (video.shareCount > 1) {
                stringResource(
                    R.string.video_label_shared_by_many,
                    video.sharerName,
                    video.shareCount - 1,
                )
            } else {
                stringResource(R.string.video_label_shared_by, video.sharerName)
            },
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun MineFooter(
    video: WatchedVideo,
    isSaving: Boolean,
    actions: MyVideosActions,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToeicFilterChip(
            text =
                stringResource(
                    if (video.isPublic) {
                        R.string.video_label_sharing
                    } else {
                        R.string.video_action_share
                    },
                ),
            selected = video.isPublic,
            onClick = { if (!isSaving) actions.onShareClick(video) },
        )
        Box(modifier = Modifier.weight(1f))
        IconButton(onClick = { actions.onRemoveClick(video) }, enabled = !isSaving) {
            Icon(
                painter = painterResource(R.drawable.ic_trash),
                contentDescription = stringResource(R.string.video_cd_remove, video.title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ChangeDialog(
    dialog: MyVideosDialog,
    actions: MyVideosActions,
) {
    val isRemoving = dialog is MyVideosDialog.Remove
    val titleRes =
        if (isRemoving) R.string.video_dialog_remove_title else R.string.video_dialog_share_title
    val bodyRes =
        if (isRemoving) R.string.video_dialog_remove_body else R.string.video_dialog_share_body
    AskSheet(
        title = stringResource(titleRes),
        body = stringResource(bodyRes, dialog.video.title),
        confirmText =
            stringResource(
                if (isRemoving) R.string.video_action_remove else R.string.video_action_share,
            ),
        dismissText = stringResource(R.string.video_action_cancel),
        onConfirm = actions.onDialogConfirm,
        onDismiss = actions.onDialogDismiss,
        mascotResId = if (isRemoving) R.drawable.oy2_confused else R.drawable.oy2_teamwork,
        isDestructive = isRemoving,
    )
}

@Composable
private fun MyVideosTab.label(state: MyVideosUiState): String =
    when (this) {
        MyVideosTab.MINE -> stringResource(R.string.video_tab_mine, state.mine.size)
        MyVideosTab.SHARED -> stringResource(R.string.video_tab_shared, state.shared.size)
    }

@Composable
private fun MyVideosMessage.text(): String =
    when (this) {
        MyVideosMessage.Removed -> stringResource(R.string.video_msg_removed)
        MyVideosMessage.RemoveFailed -> stringResource(R.string.video_msg_remove_failed)
        MyVideosMessage.Shared -> stringResource(R.string.video_msg_shared)
        MyVideosMessage.ShareStopped -> stringResource(R.string.video_msg_share_stopped)
        MyVideosMessage.ShareFailed -> stringResource(R.string.video_msg_share_failed)
        is MyVideosMessage.AlreadyShared ->
            stringResource(R.string.video_msg_already_shared, duplicate.firstBy)
    }

private fun previewVideo(
    id: String,
    title: String,
    isPublic: Boolean = false,
) = WatchedVideo(id, id, title, 245, "", isPublic, "Minh Anh", 3)

private val PreviewState =
    MyVideosUiState(
        isSignedIn = true,
        mine =
            listOf(
                previewVideo("a", "How to order coffee like a local", isPublic = true),
                previewVideo("b", "A day at the office: small talk"),
                previewVideo("c", "Negotiating a contract"),
            ),
        shared = listOf(previewVideo("d", "At the airport check-in desk")),
        progress =
            mapOf(
                "a" to WatchProgress("a", 100, 245, 41, completed = false),
                "b" to WatchProgress("b", 245, 245, 100, completed = true),
            ),
        isLoading = false,
    )

@Composable
private fun PreviewScreen(state: MyVideosUiState) {
    ToeicSpaceTheme { MyVideosScreen(state = state, actions = MyVideosActions()) }
}

@Preview(name = "My videos", widthDp = 390, heightDp = 820)
@Composable
private fun MyVideosPreview() = PreviewScreen(PreviewState)

@Preview(name = "My videos · shared", widthDp = 390, heightDp = 820)
@Composable
private fun MyVideosSharedPreview() =
    PreviewScreen(PreviewState.copy(tab = MyVideosTab.SHARED, refreshError = AppError.Network))

@Preview(name = "My videos · empty, wrong link", widthDp = 390, heightDp = 820)
@Composable
private fun MyVideosEmptyPreview() =
    PreviewScreen(
        MyVideosUiState(
            isSignedIn = true,
            isLoading = false,
            link = "https://example.com",
            isLinkInvalid = true,
        ),
    )

@Preview(name = "My videos · guest", widthDp = 390, heightDp = 820)
@Composable
private fun MyVideosGuestPreview() =
    PreviewScreen(MyVideosUiState(isSignedIn = false, isLoading = false))

package com.toeicspace.android.feature.video.presentation.watch

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.BottomActionBar
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.EvenButtonRow
import com.toeicspace.android.core.ui.components.KeepScreenOn
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.SceneAppBar
import com.toeicspace.android.core.ui.components.SearchToggleKey
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SignInRequiredState
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.components.ToeicSearchField
import com.toeicspace.android.core.ui.components.pageBackground
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.core.ui.theme.VideoBackdrop
import com.toeicspace.android.core.ui.theme.hardShadow
import com.toeicspace.android.feature.video.domain.OpenedVideo
import com.toeicspace.android.feature.video.domain.TranscriptLine
import com.toeicspace.android.feature.video.domain.searchLines

/** Scroll the transcript so the spoken line sits this many rows below the top. */
private const val ACTIVE_LINE_OFFSET_ROWS = 1

private const val PLAYER_WEIGHT_WIDE = 1.2f

data class VideoWatchActions(
    val onBackClick: () -> Unit = {},
    val onSignInClick: () -> Unit = {},
    val onSignUpClick: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onRetrySubtitles: () -> Unit = {},
    val onToggleTranslation: () -> Unit = {},
    val onPlaybackTime: (Double, Double) -> Unit = { _, _ -> },
    val onPlayingChange: (Boolean) -> Unit = {},
    val onPlayerError: (Int) -> Unit = {},
    val onLineClick: (Int) -> Unit = {},
    val onReplayLine: () -> Unit = {},
    val onSlowLine: () -> Unit = {},
    val onNextLine: () -> Unit = {},
    val onSeekHandled: () -> Unit = {},
    val onWordClick: (lineIndex: Int, position: Int) -> Unit = { _, _ -> },
    val onCardWordClick: (position: Int) -> Unit = {},
    val onRetryWord: () -> Unit = {},
    val onSaveWord: () -> Unit = {},
    val onWordCardDismiss: () -> Unit = {},
    val exercise: ExerciseActions = ExerciseActions(),
)

@Composable
internal fun VideoWatchRoute(
    onBackClick: () -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
    viewModel: VideoWatchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    VideoWatchScreen(
        state = state,
        actions =
            VideoWatchActions(
                onBackClick = onBackClick,
                onSignInClick = onSignInClick,
                onSignUpClick = onSignUpClick,
                onRetry = viewModel::onRetry,
                onRetrySubtitles = viewModel::onRetrySubtitles,
                onToggleTranslation = viewModel::onToggleTranslation,
                onPlaybackTime = viewModel::onPlaybackTime,
                onPlayingChange = viewModel::onPlayingChange,
                onPlayerError = viewModel::onPlayerError,
                onLineClick = viewModel::onLineClick,
                onReplayLine = viewModel::onReplayLine,
                onSlowLine = viewModel::onSlowLine,
                onNextLine = viewModel::onNextLine,
                onSeekHandled = viewModel::onSeekHandled,
                onWordClick = viewModel::onWordClick,
                onCardWordClick = viewModel::onCardWordClick,
                onRetryWord = viewModel::onRetryWord,
                onSaveWord = viewModel::onSaveWord,
                onWordCardDismiss = viewModel::onWordCardDismiss,
                exercise =
                    ExerciseActions(
                        onModeSelect = viewModel::onModeSelect,
                        onListen = viewModel::onListen,
                        onPreviousSentence = viewModel::onPreviousSentence,
                        onNextSentence = viewModel::onNextSentence,
                        onBlankChange = viewModel::onBlankChange,
                        onRewriteChange = viewModel::onRewriteChange,
                        onCheck = viewModel::onCheck,
                        onHint = viewModel::onHint,
                        onReveal = viewModel::onReveal,
                        onRetrySentence = viewModel::onRetrySentence,
                    ),
            ),
    )
}

/**
 * The reader: the YouTube player on top (beside the transcript on wide screens), the play controls, then the
 * English lines with their Vietnamese translation. The spoken line is lit and kept in view; tapping a line jumps
 * there and tapping a word opens its card. In the exercise modes one sentence at a time takes its place.
 */
@Composable
internal fun VideoWatchScreen(
    state: VideoWatchUiState,
    actions: VideoWatchActions,
    modifier: Modifier = Modifier,
    windowWidth: WindowWidth = currentWindowWidth(),
    playerContent: @Composable (
        OpenedVideo,
        Int,
        YouTubePlayerController,
    ) -> Unit = { video, start, controller ->
        YouTubePlayer(
            videoId = video.videoId,
            startSeconds = start,
            controller = controller,
            onTime = actions.onPlaybackTime,
            onPlayingChange = actions.onPlayingChange,
            onError = actions.onPlayerError,
        )
    },
) {
    // Null while the search box over the transcript is closed.
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    val canSearch = state.lines.isNotEmpty() && !state.exercise.isActive
    Scaffold(
        modifier = modifier.pageBackground(),
        containerColor = Color.Transparent,
        topBar = {
            SceneAppBar(
                title = state.title.ifBlank { stringResource(R.string.video_title_catalog) },
                onBackClick = actions.onBackClick,
                scene = ToeicScene.LIGHTHOUSE_MORNING,
                compact = true,
            ) {
                if (canSearch) {
                    SearchToggleKey(
                        isOpen = query != null,
                        onToggle = { query = if (query == null) "" else null },
                        contentDescription = stringResource(R.string.video_cd_search_lines),
                    )
                }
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
        ) {
            when (val load = state.video) {
                VideoLoad.Loading -> LoadingState()
                VideoLoad.SignInRequired ->
                    SignInRequiredState(
                        onSignUpClick = actions.onSignUpClick,
                        onSignInClick = actions.onSignInClick,
                        title = stringResource(R.string.video_title_sign_in),
                        body = stringResource(R.string.video_body_sign_in),
                    )
                is VideoLoad.Failed ->
                    ErrorState(
                        error = load.error,
                        onRetry = actions.onRetry.takeUnless { load.error.isVideoGone() },
                        title = stringResource(R.string.video_title_open_error),
                        body = load.error.videoMessage(),
                        onSignInClick = actions.onSignInClick,
                    )
                is VideoLoad.Ready ->
                    Reader(
                        load = load,
                        state = state,
                        actions = actions,
                        search =
                            TranscriptSearch(
                                query = query.takeIf { canSearch },
                                onQueryChange = { query = it },
                            ),
                        windowWidth = windowWidth,
                        playerContent = playerContent,
                    )
            }
        }
    }
    state.wordCard?.let { card ->
        WordCardSheet(
            state = card,
            onWordClick = actions.onCardWordClick,
            onRetry = actions.onRetryWord,
            onSave = actions.onSaveWord,
            onDismiss = actions.onWordCardDismiss,
        )
    }
}

/** The search over the transcript; a null [query] shows every line. */
private data class TranscriptSearch(
    val query: String?,
    val onQueryChange: (String?) -> Unit,
)

@Composable
private fun Reader(
    load: VideoLoad.Ready,
    state: VideoWatchUiState,
    actions: VideoWatchActions,
    search: TranscriptSearch,
    windowWidth: WindowWidth,
    playerContent: @Composable (OpenedVideo, Int, YouTubePlayerController) -> Unit,
) {
    if (state.isPlaying) KeepScreenOn()
    val controller = remember(load.video.videoId) { YouTubePlayerController() }
    LaunchedEffect(state.pendingSeekSeconds, state.pendingCue) {
        if (state.pendingSeekSeconds == null && state.pendingCue == null) return@LaunchedEffect
        state.pendingSeekSeconds?.let(controller::seekTo)
        state.pendingCue?.let { cue ->
            controller.setRate(cue.rate)
            if (cue.play) controller.play() else controller.pause()
        }
        actions.onSeekHandled()
    }
    val player: @Composable ColumnScope.() -> Unit = {
        if (state.playerErrorCode != null) {
            PlayerErrorNotice()
        } else {
            playerContent(load.video, load.startSeconds, controller)
        }
        Controls(
            state = state,
            onPlayPause = {
                when {
                    state.isPlaying -> controller.pause()
                    // The player stopped at the end of the sentence: play it again, not the next one.
                    state.exercise.isActive -> actions.exercise.onListen(false)
                    else -> controller.play()
                }
            },
            actions = actions,
        )
    }
    if (windowWidth.isAtLeastMedium) {
        Row(
            modifier = Modifier.fillMaxSize().padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Column(
                modifier = Modifier.weight(PLAYER_WEIGHT_WIDE),
                verticalArrangement = Arrangement.spacedBy(Spacing.smd),
            ) {
                player()
            }
            Transcript(state, actions, search, modifier = Modifier.weight(1f))
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) { player() }
            Transcript(state, actions, search, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun PlayerErrorNotice() {
    Box(
        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).padding(Spacing.space1),
        contentAlignment = Alignment.Center,
    ) {
        Surface(color = VideoBackdrop, modifier = Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(Spacing.lg)) {
                Text(
                    text = stringResource(R.string.video_body_player_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnHero,
                )
            }
        }
    }
}

@Composable
private fun Controls(
    state: VideoWatchUiState,
    onPlayPause: () -> Unit,
    actions: VideoWatchActions,
) {
    val hasLines = state.lines.isNotEmpty()
    val exercise = state.exercise
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        ToeicIconButton(
            onClick = {
                if (exercise.isActive) actions.exercise.onListen(false) else actions.onReplayLine()
            },
            enabled = hasLines,
            contentDescription = stringResource(R.string.video_cd_replay_line),
        ) {
            Icon(painter = painterResource(R.drawable.ic_rotate_ccw), contentDescription = null)
        }
        FilledIconButton(
            onClick = onPlayPause,
            enabled = state.playerErrorCode == null,
            modifier = Modifier.size(Spacing.xxl),
        ) {
            Icon(
                painter =
                    painterResource(
                        if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
                    ),
                contentDescription =
                    stringResource(
                        if (state.isPlaying) R.string.video_cd_pause else R.string.video_cd_play,
                    ),
            )
        }
        ToeicIconButton(
            onClick = {
                if (exercise.isActive) actions.exercise.onNextSentence() else actions.onNextLine()
            },
            enabled = if (exercise.isActive) exercise.nextIndex != null else hasLines,
            contentDescription = stringResource(R.string.video_cd_next_line),
        ) {
            Icon(painter = painterResource(R.drawable.ic_chevron_right), contentDescription = null)
        }
        Box(modifier = Modifier.weight(1f))
        if (state.hasTranslation) {
            ToeicFilterChip(
                text = stringResource(R.string.video_action_translation),
                selected = state.showTranslation,
                onClick = actions.onToggleTranslation,
            )
        }
    }
}

@Composable
private fun Transcript(
    state: VideoWatchUiState,
    actions: VideoWatchActions,
    search: TranscriptSearch,
    modifier: Modifier = Modifier,
) {
    when (val subtitles = state.subtitles) {
        SubtitleLoad.Loading ->
            TranscriptNotice(
                stringResource(R.string.video_label_loading_subs),
                modifier,
            )
        SubtitleLoad.Preparing ->
            TranscriptNotice(
                stringResource(R.string.video_label_preparing),
                modifier,
            )
        is SubtitleLoad.Failed ->
            ErrorState(
                error = subtitles.error,
                onRetry = actions.onRetrySubtitles.takeUnless { subtitles.error.isVideoGone() },
                title = stringResource(R.string.video_title_subs_error),
                body = subtitles.error.videoMessage(),
                fullScreen = false,
                modifier = modifier.padding(Spacing.md),
            )
        SubtitleLoad.Ready ->
            Column(modifier = modifier) {
                if (state.lines.isNotEmpty() && state.playerErrorCode == null) {
                    ReaderModeRow(
                        selected = state.exercise.mode,
                        onSelect = actions.exercise.onModeSelect,
                        modifier = Modifier.padding(top = Spacing.xs),
                    )
                }
                if (state.exercise.isActive) {
                    ExercisePanel(
                        exercise = state.exercise,
                        line = state.lines.getOrNull(state.exercise.index),
                        showTranslation = state.showTranslation,
                        actions = actions.exercise,
                        modifier = Modifier.weight(1f),
                    )
                } else if (search.query != null) {
                    ToeicSearchField(
                        query = search.query,
                        onQueryChange = search.onQueryChange,
                        placeholder = stringResource(R.string.video_hint_search_lines),
                        autoFocus = true,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.md)
                                .padding(top = Spacing.smd),
                    )
                    FoundLines(state, actions, search, Modifier.weight(1f).imePadding())
                } else {
                    TranscriptList(state, actions, Modifier.weight(1f))
                    if (state.lines.isNotEmpty() && state.playerErrorCode == null) {
                        LineBar(actions)
                    }
                }
            }
    }
}

@Composable
private fun LineBar(actions: VideoWatchActions) {
    BottomActionBar {
        EvenButtonRow(modifier = Modifier.weight(1f), spacing = Spacing.smd) {
            SecondaryButton(
                text = stringResource(R.string.video_action_replay),
                onClick = actions.onReplayLine,
                leadingIcon = { BarIcon(R.drawable.ic_refresh) },
            )
            SecondaryButton(
                text = stringResource(R.string.video_action_slow),
                onClick = actions.onSlowLine,
                leadingIcon = { BarIcon(R.drawable.ic_snail) },
            )
        }
    }
}

@Composable
private fun BarIcon(
    @DrawableRes iconRes: Int,
) = Icon(
    painter = painterResource(iconRes),
    contentDescription = null,
    modifier = Modifier.size(Dimens.iconSm),
)

@Composable
private fun TranscriptNotice(
    text: String,
    modifier: Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(Spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Top,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(Dimens.iconSm),
            strokeWidth = Dimens.strokeThin,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The lines that hold the typed words; tapping one plays it and goes back to the whole transcript. */
@Composable
private fun FoundLines(
    state: VideoWatchUiState,
    actions: VideoWatchActions,
    search: TranscriptSearch,
    modifier: Modifier,
) {
    val query = search.query.orEmpty()
    val found = remember(query, state.lines) { state.lines.searchLines(query) }
    if (found.isEmpty()) {
        Text(
            text = stringResource(R.string.video_body_search_lines_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(Spacing.lg),
        )
        return
    }
    LazyColumn(
        modifier = modifier.transcriptCard(),
        contentPadding = PaddingValues(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        items(found, key = { it }) { index ->
            TranscriptRow(
                line = state.lines[index],
                active = index == state.activeIndex,
                showTranslation = state.showTranslation,
                linkStyles = TextLinkStyles(style = SpanStyle(color = OceanicInk)),
                onClick = {
                    actions.onLineClick(index)
                    search.onQueryChange(null)
                },
                onWordClick = actions.onWordClick,
            )
        }
    }
}

@Composable
private fun Modifier.transcriptCard(): Modifier {
    val shape = MaterialTheme.shapes.medium
    return fillMaxWidth()
        .padding(horizontal = Spacing.md, vertical = Spacing.smd)
        .hardShadow(shape)
        .clip(shape)
        .background(CardSurface)
        .border(Dimens.strokeThin, CardBorder, shape)
}

@Composable
private fun TranscriptList(
    state: VideoWatchUiState,
    actions: VideoWatchActions,
    modifier: Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.activeIndex) {
        if (state.activeIndex >= 0 && !listState.isScrollInProgress) {
            listState.animateScrollToItem(
                (state.activeIndex - ACTIVE_LINE_OFFSET_ROWS).coerceAtLeast(0),
            )
            // Under the player there may be room for one line only: then it goes to the top, so
            // its translation is not cut off at the bottom.
            val info = listState.layoutInfo
            val row = info.visibleItemsInfo.find { it.index == state.activeIndex }
            if (row == null || row.offset + row.size > info.viewportEndOffset) {
                listState.animateScrollToItem(state.activeIndex)
            }
        }
    }
    val linkStyles = TextLinkStyles(style = SpanStyle(color = OceanicInk))
    LazyColumn(
        state = listState,
        modifier = modifier.transcriptCard().testTag(TestTags.VIDEO_TRANSCRIPT),
        contentPadding = PaddingValues(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        itemsIndexed(state.lines, key = { _, line -> line.index }) { index, line ->
            TranscriptRow(
                line = line,
                active = index == state.activeIndex,
                showTranslation = state.showTranslation,
                linkStyles = linkStyles,
                onClick = { actions.onLineClick(index) },
                onWordClick = actions.onWordClick,
            )
        }
    }
}

@Composable
private fun TranscriptRow(
    line: TranscriptLine,
    active: Boolean,
    showTranslation: Boolean,
    linkStyles: TextLinkStyles,
    onClick: () -> Unit,
    onWordClick: (lineIndex: Int, position: Int) -> Unit,
) {
    val text = remember(line, linkStyles) { line.linkedText(linkStyles, onWordClick) }
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = if (active) SkyTone.container else Color.Transparent,
        border = if (active) BorderStroke(Dimens.strokeThin, AccentBlue) else null,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.smd, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.space6),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                color = OceanicInk,
            )
            if (showTranslation && line.translation != null) {
                Text(
                    text = line.translation,
                    style = AppTextStyles.Translation,
                    color = InkSoft,
                )
            }
        }
    }
}

/** Every word is its own link to the word card; the spaces between them stay plain. */
private fun TranscriptLine.linkedText(
    styles: TextLinkStyles,
    onWordClick: (lineIndex: Int, position: Int) -> Unit,
): AnnotatedString =
    buildAnnotatedString {
        words.forEachIndexed { position, word ->
            if (position > 0) append(' ')
            withLink(
                LinkAnnotation.Clickable(tag = word, styles = styles) {
                    onWordClick(index, position)
                },
            ) { append(word) }
        }
    }

/** The video itself cannot be shown (no English subtitles, removed): retrying will not help. */
private fun AppError.isVideoGone(): Boolean =
    this is AppError.Server && (code == CODE_NO_ENGLISH || code == CODE_VIDEO_UNAVAILABLE)

@Composable
private fun AppError.videoMessage(): String? =
    when ((this as? AppError.Server)?.code) {
        CODE_NO_ENGLISH -> stringResource(R.string.video_body_no_english)
        CODE_VIDEO_UNAVAILABLE -> stringResource(R.string.video_body_unavailable)
        CODE_SUBTITLES_TIMEOUT -> stringResource(R.string.video_body_subs_timeout)
        CODE_QUOTA_EXCEEDED -> stringResource(R.string.video_body_quota)
        CODE_UPSTREAM_UNAVAILABLE -> stringResource(R.string.video_body_upstream)
        else -> null
    }

private val PreviewVideo =
    OpenedVideo(
        "abcdefghijk",
        "How to order coffee like a local",
        245,
        "en",
        emptyList(),
        emptyList(),
    )

private val PreviewLines =
    listOf(
        TranscriptLine(
            0,
            0.0,
            2.5,
            "Hi everyone, welcome back to the channel.",
            "Chào mọi người, chào mừng trở lại kênh.",
        ),
        TranscriptLine(
            1,
            2.5,
            5.0,
            "Today we are going to order coffee.",
            "Hôm nay chúng ta sẽ gọi cà phê.",
        ),
        TranscriptLine(
            2,
            5.0,
            8.0,
            "Could I get a large latte, please?",
            "Cho tôi một ly latte lớn nhé?",
        ),
    )

@Composable
private fun PreviewPlayer() {
    Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
        Surface(color = VideoBackdrop, modifier = Modifier.fillMaxSize()) {}
    }
}

@Preview(
    name = "Reader · phone",
    widthDp = 390,
    heightDp = 820,
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
)
@Composable
private fun VideoWatchPreview() {
    ToeicSpaceTheme {
        VideoWatchScreen(
            state =
                VideoWatchUiState(
                    title = PreviewVideo.title,
                    video = VideoLoad.Ready(PreviewVideo, 0),
                    subtitles = SubtitleLoad.Ready,
                    lines = PreviewLines,
                    activeIndex = 1,
                    hasTranslation = true,
                ),
            actions = VideoWatchActions(),
            playerContent = { _, _, _ -> PreviewPlayer() },
        )
    }
}

@Preview(
    name = "Reader · preparing",
    widthDp = 390,
    heightDp = 820,
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
)
@Composable
private fun VideoWatchPreparingPreview() {
    ToeicSpaceTheme {
        VideoWatchScreen(
            state =
                VideoWatchUiState(
                    video = VideoLoad.Ready(PreviewVideo, 0),
                    subtitles = SubtitleLoad.Preparing,
                ),
            actions = VideoWatchActions(),
            playerContent = { _, _, _ -> PreviewPlayer() },
        )
    }
}

@Preview(
    name = "Reader · guest",
    widthDp = 390,
    heightDp = 820,
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
)
@Composable
private fun VideoWatchGuestPreview() {
    ToeicSpaceTheme {
        VideoWatchScreen(
            state = VideoWatchUiState(video = VideoLoad.SignInRequired),
            actions = VideoWatchActions(),
        )
    }
}

@Preview(
    name = "Reader · no English",
    widthDp = 390,
    heightDp = 820,
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
)
@Composable
private fun VideoWatchNoEnglishPreview() {
    ToeicSpaceTheme {
        VideoWatchScreen(
            state =
                VideoWatchUiState(
                    video = VideoLoad.Failed(AppError.Server(CODE_NO_ENGLISH, 404)),
                ),
            actions = VideoWatchActions(),
        )
    }
}

package com.toeicspace.android.feature.dictation.presentation.play

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.BottomActionBar
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.MAX_STARS
import com.toeicspace.android.core.ui.components.MascotTip
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SceneHeader
import com.toeicspace.android.core.ui.components.SceneImage
import com.toeicspace.android.core.ui.components.SceneTopBar
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SegmentMark
import com.toeicspace.android.core.ui.components.SegmentStrip
import com.toeicspace.android.core.ui.components.StarRow
import com.toeicspace.android.core.ui.components.StatTile
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.components.ToeicSnackbarHost
import com.toeicspace.android.core.ui.components.pageBackground
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.BrandDiagonalBrush
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SubtleBorder
import com.toeicspace.android.feature.dictation.domain.CheckedWord
import com.toeicspace.android.feature.dictation.domain.DictationKeyword
import com.toeicspace.android.feature.dictation.domain.DictationMode
import com.toeicspace.android.feature.dictation.domain.DictationNote
import com.toeicspace.android.feature.dictation.domain.DictationSkeleton
import com.toeicspace.android.feature.dictation.domain.DictationVocabWord
import com.toeicspace.android.feature.dictation.domain.HintMode
import com.toeicspace.android.feature.dictation.domain.SkeletonWord
import com.toeicspace.android.feature.dictation.domain.WordStatus
import com.toeicspace.android.feature.vocabulary.presentation.components.rememberWordSpeaker

private val PageMaxWidth = 1000.dp
private val PhoneMaxWidth = 640.dp
private val LoadingHeight = 96.dp
private val ListenSize = 70.dp
private val PanelListenSize = 112.dp
private val ListenLip = 5.dp

/** The scene's share of a wide window. */
private const val PANEL_SHARE = 0.36f
private val ListenIcon = 32.dp
private val HeaderMascot = 84.dp
private val FeedbackMascot = 72.dp
private val FinishMascot = 160.dp
private val FinishStar = 64.dp
private val SlotShape = RoundedCornerShape(8.dp)
private val LineStroke = 3.dp

/** Kept free beside a long word for its quotes or full stop. */
private val PunctuationRoom = 32.dp

/** Width of a letter cell as a share of the font size. */
private const val LETTER_WIDTH = 0.95f
private const val SUPPORT_WEIGHT = 0.8f
private const val SENTENCE_WEIGHT = 1.2f
private const val PERCENT = 100

data class DictationPlayActions(
    val onBackClick: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onRetrySentence: () -> Unit = {},
    val onSignInClick: () -> Unit = {},
    val onPlay: () -> Unit = {},
    val onPlaySlow: () -> Unit = {},
    val onTypedChange: (String) -> Unit = {},
    val onCheck: () -> Unit = {},
    val onHint: (HintMode) -> Unit = {},
    val onReveal: () -> Unit = {},
    val onWriteAgain: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onSentenceSelect: (Int) -> Unit = {},
    val onInterludeDone: () -> Unit = {},
    val onVoiceSelect: (String) -> Unit = {},
    val onVoicePreview: (String) -> Unit = {},
    val onPlayAgain: () -> Unit = {},
)

@Composable
internal fun DictationPlayRoute(
    onBackClick: () -> Unit,
    onSignInClick: () -> Unit,
    viewModel: DictationPlayViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val audioFailed = stringResource(R.string.dictation_msg_audio_failed)
    val actionFailed = stringResource(R.string.dictation_msg_action_failed)
    // Leaving the screen or the app silences the sentence.
    LifecycleStartEffect(viewModel) {
        viewModel.onScreenStarted()
        onStopOrDispose { viewModel.onScreenStopped() }
    }
    val event = events.firstOrNull()
    LaunchedEffect(event) {
        if (event == null) return@LaunchedEffect
        val message =
            when (event) {
                DictationPlayEvent.AudioFailed -> audioFailed
                is DictationPlayEvent.ActionFailed -> actionFailed
            }
        snackbarHostState.showSnackbar(message)
        viewModel.onEventShown(event)
    }
    DictationPlayScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        actions =
            DictationPlayActions(
                onBackClick = onBackClick,
                onRetry = viewModel::onRetry,
                onRetrySentence = viewModel::onRetrySentence,
                onSignInClick = onSignInClick,
                onPlay = viewModel::onPlay,
                onPlaySlow = viewModel::onPlaySlow,
                onTypedChange = viewModel::onTypedChange,
                onCheck = viewModel::onCheck,
                onHint = viewModel::onHint,
                onReveal = viewModel::onReveal,
                onWriteAgain = viewModel::onWriteAgain,
                onNext = viewModel::onNext,
                onSentenceSelect = viewModel::onSentenceSelect,
                onInterludeDone = viewModel::onInterludeDone,
                onVoiceSelect = viewModel::onVoiceSelect,
                onVoicePreview = viewModel::onVoicePreview,
                onPlayAgain = viewModel::onPlayAgain,
            ),
    )
}

@Composable
internal fun DictationPlayScreen(
    state: DictationPlayUiState,
    actions: DictationPlayActions,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    windowWidth: WindowWidth = currentWindowWidth(),
) {
    val isReady = state.error == null && !state.isLoading && !state.isEmpty
    val isWriting = isReady && state.finished == null && state.interlude == null
    // Wide tablets: the scene and its keys stand beside the sentence.
    val hasSidePanel = isWriting && windowWidth == WindowWidth.EXPANDED
    Scaffold(
        modifier = modifier.pageBackground(),
        containerColor = Color.Transparent,
        snackbarHost = { ToeicSnackbarHost(snackbarHostState) },
        topBar = {
            if (!hasSidePanel) PlayHeader(state = state, actions = actions, isReady = isReady)
        },
        bottomBar = {
            if (isReady && state.interlude != null && state.finished == null) {
                BottomActionBar {
                    PrimaryButton(
                        text =
                            stringResource(
                                R.string.dictation_action_start_writing,
                                state.index + 1,
                            ),
                        onClick = actions.onInterludeDone,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
    ) { padding ->
        if (hasSidePanel) {
            Row(modifier = Modifier.fillMaxSize()) {
                PlaySidePanel(
                    state = state,
                    actions = actions,
                    modifier = Modifier.fillMaxHeight().fillMaxWidth(PANEL_SHARE),
                )
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .padding(padding)
                            .consumeWindowInsets(padding)
                            .imePadding()
                            .padding(horizontal = Spacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(modifier = Modifier.widthIn(max = PhoneMaxWidth).padding(Spacing.md)) {
                        SentenceStrip(state = state, onSelect = actions.onSentenceSelect)
                    }
                    PlayContent(state, actions, WindowWidth.COMPACT)
                }
            }
            return@Scaffold
        }
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            when {
                state.error != null ->
                    ErrorState(
                        error = state.error,
                        onRetry = actions.onRetry,
                        title = stringResource(R.string.dictation_title_error_play),
                    ) {
                        TextButton(onClick = actions.onBackClick) {
                            Text(stringResource(R.string.dictation_action_back_to_map))
                        }
                    }
                state.isLoading ->
                    LoadingState(message = stringResource(R.string.dictation_loading_play))
                state.isEmpty ->
                    EmptyState(
                        title = stringResource(R.string.dictation_title_empty_stage),
                        body = stringResource(R.string.dictation_body_empty_stage),
                        mascotResId = R.drawable.oy2_search,
                        actionText = stringResource(R.string.dictation_action_back_to_map),
                        onAction = actions.onBackClick,
                    )
                else -> PlayContent(state, actions, windowWidth)
            }
        }
    }
}

/** Where the learner is in the stage, then the keys to listen, on the scene of the game. */
@Composable
private fun PlayHeader(
    state: DictationPlayUiState,
    actions: DictationPlayActions,
    isReady: Boolean,
) {
    val isDark = LocalToeicColors.current.isDark
    val isInStage = isReady && state.finished == null
    val isWriting = isInStage && state.interlude == null
    // Medium windows keep the help beside the sentence.
    val hasHelp = isWriting && !currentWindowWidth().isAtLeastMedium
    SceneHeader(
        scene = if (isDark) ToeicScene.WINDMILL.atNight else ToeicScene.WINDMILL,
        compact = !isInStage,
    ) {
        PlayTopBar(state = state, actions = actions, isReady = isReady, hasHelp = hasHelp)
        if (isInStage) SentenceStrip(state = state, onSelect = actions.onSentenceSelect)
        if (isWriting) {
            ListenControls(
                isPlaying = state.isPlaying,
                onPlay = actions.onPlay,
                onPlaySlow = actions.onPlaySlow,
            )
        }
    }
}

/** The scene on the left of a wide window: the way back, the big listen key and Oysteic. */
@Composable
private fun PlaySidePanel(
    state: DictationPlayUiState,
    actions: DictationPlayActions,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalToeicColors.current.isDark
    Box(modifier = modifier.clipToBounds()) {
        SceneImage(
            scene = if (isDark) ToeicScene.WINDMILL.atNight else ToeicScene.WINDMILL,
            modifier = Modifier.matchParentSize(),
        )
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            PlayTopBar(state = state, actions = actions, isReady = true)
            Spacer(modifier = Modifier.height(Spacing.xl))
            ListenButton(
                isPlaying = state.isPlaying,
                onClick = actions.onPlay,
                size = PanelListenSize,
            )
            SecondaryButton(
                text = stringResource(R.string.dictation_action_slow),
                onClick = actions.onPlaySlow,
                compact = true,
                leadingIcon = { SmallIcon(R.drawable.ic_snail) },
            )
            MascotView(
                mascotResId = R.drawable.oy2_listening,
                size = FinishMascot,
                isFloating = false,
            )
        }
    }
}

@Composable
private fun PlayTopBar(
    state: DictationPlayUiState,
    actions: DictationPlayActions,
    isReady: Boolean,
    hasHelp: Boolean = false,
) {
    val stage = stringResource(R.string.dictation_label_stage, state.stage)
    SceneTopBar(
        title =
            when {
                state.finished != null ->
                    stringResource(R.string.dictation_title_finish, state.stage)
                isReady ->
                    stringResource(
                        R.string.dictation_title_play,
                        state.stage,
                        state.index + 1,
                    )
                else -> stage
            },
        subtitle =
            stringResource(R.string.dictation_label_level, state.level) + " · " +
                stringResource(state.mode.labelRes()),
        onBackClick = actions.onBackClick,
        actions = {
            if (hasHelp) SentenceHelp(state)
            if (state.voices.isNotEmpty()) {
                VoicePicker(
                    voices = state.voices,
                    selected = state.voice,
                    onSelect = actions.onVoiceSelect,
                    onPreview = actions.onVoicePreview.takeIf { state.current != null },
                )
            }
        },
    )
}

private fun DictationMode.labelRes(): Int =
    when (this) {
        DictationMode.BASIC -> R.string.dictation_mode_basic
        DictationMode.PRO -> R.string.dictation_mode_pro
    }

@Composable
private fun PlayContent(
    state: DictationPlayUiState,
    actions: DictationPlayActions,
    windowWidth: WindowWidth,
) {
    val wide = windowWidth.isAtLeastMedium
    // Each sentence starts at the top of its card.
    val scroll = rememberSaveable(state.index, saver = ScrollState.Saver) { ScrollState(0) }
    Column(
        modifier =
            Modifier
                .widthIn(max = if (wide) PageMaxWidth else PhoneMaxWidth)
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        if (state.isGuest) GuestBanner(onSignInClick = actions.onSignInClick)
        val finished = state.finished
        val interlude = state.interlude
        when {
            finished != null -> FinishCard(finished, actions)
            interlude != null -> InterludeWords(interlude)
            wide ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    SentencePart(state, actions, Modifier.weight(SENTENCE_WEIGHT))
                    SupportPanel(state, Modifier.weight(SUPPORT_WEIGHT))
                }
            else -> {
                SentencePart(state, actions)
                // While writing, the help waits behind its key in the header.
                if (state.phase != SentencePhase.TYPING) SupportPanel(state)
            }
        }
    }
}

/** The stage's sentences as a strip of blocks; a tap opens them all to go back to one. */
@Composable
private fun SentenceStrip(
    state: DictationPlayUiState,
    onSelect: (Int) -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val marks =
        state.sentences.mapIndexed { index, slot ->
            when {
                index == state.index -> SegmentMark.CURRENT
                slot.done -> SegmentMark.RIGHT
                else -> SegmentMark.TODO
            }
        }
    val description =
        stringResource(
            R.string.dictation_cd_strip,
            state.index + 1,
            state.sentences.size,
            state.doneCount,
        )
    SegmentStrip(
        marks = marks,
        contentDescription = description,
        modifier =
            Modifier
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.dictation_title_sentences),
                ) { isOpen = true }
                .padding(vertical = Spacing.xs),
    )
    if (isOpen) {
        SentenceSheet(
            state = state,
            onSelect = {
                isOpen = false
                onSelect(it)
            },
            onDismiss = { isOpen = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SentenceSheet(
    state: DictationPlayUiState,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = CardSurface) {
        Column(
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = Spacing.md)
                    .padding(bottom = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            Text(
                text = stringResource(R.string.dictation_title_sentences),
                style = MaterialTheme.typography.headlineSmall,
                color = OceanicInk,
                modifier = Modifier.semantics { heading() },
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                state.sentences.forEachIndexed { index, slot ->
                    SentenceKey(
                        slot = slot,
                        isCurrent = index == state.index,
                        onClick = { onSelect(index) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SentenceKey(
    slot: SentenceSlot,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    val (fill, ink) =
        when {
            isCurrent -> SkyTone.container to SkyTone.content
            slot.done -> MintTone.container to MintTone.content
            slot.unlocked -> CardSurface to OceanicInk
            else -> QuietFill to InkSoft
        }
    val shape = MaterialTheme.shapes.small
    val description = stringResource(R.string.dictation_cd_sentence, slot.number)
    Box(
        modifier =
            Modifier
                .sizeIn(minWidth = Dimens.smallKeySize, minHeight = Dimens.smallKeySize)
                .clip(shape)
                .background(fill)
                .border(
                    if (slot.unlocked) Dimens.strokeThin else Dimens.borderHairline,
                    CardBorder,
                    shape,
                ).selectable(
                    selected = isCurrent,
                    enabled = slot.unlocked,
                    role = Role.Button,
                    onClick = onClick,
                ).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = slot.number.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = ink,
        )
    }
}

@Composable
private fun GuestBanner(onSignInClick: () -> Unit) {
    val shape = MaterialTheme.shapes.small
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(PeachTone.container, shape)
                .border(Dimens.strokeThin, CardBorder, shape)
                .padding(start = Spacing.smd, end = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.dictation_msg_guest),
            style = AppTextStyles.Caption,
            color = PeachTone.content,
            modifier = Modifier.weight(1f).padding(vertical = Spacing.sm),
        )
        TextButton(onClick = onSignInClick) {
            Text(stringResource(R.string.dictation_action_sign_in))
        }
    }
}

/** The sentence to fill, how it went, and the keys to go on. */
@Composable
private fun SentencePart(
    state: DictationPlayUiState,
    actions: DictationPlayActions,
    modifier: Modifier = Modifier,
) {
    val skeleton = state.skeleton
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        when {
            state.skeletonError != null ->
                ErrorState(
                    error = state.skeletonError,
                    onRetry = actions.onRetrySentence,
                    fullScreen = false,
                )
            skeleton == null ->
                ToeicCard(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(LoadingHeight),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(Dimens.progressSm),
                            strokeWidth = Dimens.strokeThin,
                        )
                    }
                }
            else -> {
                SentenceCard(state = state, skeleton = skeleton)
                if (state.phase == SentencePhase.TYPING) {
                    AnswerField(state = state, actions = actions)
                    HintKeys(state = state, actions = actions)
                }
                Feedback(state)
                SentenceActions(state, actions)
            }
        }
    }
}

@Composable
private fun SentenceCard(
    state: DictationPlayUiState,
    skeleton: DictationSkeleton,
) {
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.smd)) {
            Text(
                text =
                    stringResource(
                        R.string.dictation_label_sentence_size,
                        skeleton.words.size,
                        skeleton.words.sumOf { it.length },
                    ),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = AccentBlue,
                modifier = Modifier.weight(1f),
            )
            if (state.attempts > 0) {
                Counter(stringResource(R.string.dictation_label_attempts, state.attempts))
            }
            if (state.hints > 0) {
                Counter(stringResource(R.string.dictation_label_hints_used, state.hints))
            }
        }
        if (state.showSupport && skeleton.translation.isNotBlank()) {
            Text(
                text = skeleton.translation,
                style = MaterialTheme.typography.titleMedium,
                color = OceanicInk,
            )
        }
        WordSlots(skeleton = skeleton, state = state)
    }
}

@Composable
private fun Counter(text: String) {
    Text(text = text, style = AppTextStyles.HelperText, color = InkSoft)
}

/** A big round key to listen, the slow replay, and Oysteic with its headphones. */
@Composable
private fun ListenControls(
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onPlaySlow: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        ListenButton(isPlaying = isPlaying, onClick = onPlay)
        SecondaryButton(
            text = stringResource(R.string.dictation_action_slow),
            onClick = onPlaySlow,
            compact = true,
            leadingIcon = { SmallIcon(R.drawable.ic_snail) },
        )
        Spacer(modifier = Modifier.weight(1f))
        MascotView(
            mascotResId = R.drawable.oy2_listening,
            size = HeaderMascot,
            isFloating = false,
        )
    }
}

@Composable
private fun ListenButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    size: Dp = ListenSize,
) {
    val colors = LocalToeicColors.current
    val listening = stringResource(R.string.dictation_cd_listening)
    val listen = stringResource(R.string.dictation_action_listen)
    Box(
        modifier =
            Modifier
                .size(width = size, height = size + ListenLip)
                .background(colors.buttonShadow, CircleShape)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = if (isPlaying) listening else listen },
    ) {
        Box(
            modifier =
                Modifier
                    .size(size)
                    .background(BrandDiagonalBrush, CircleShape)
                    .border(Dimens.strokeThin, colors.line, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (isPlaying) {
                SoundBars()
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_volume),
                    contentDescription = null,
                    tint = OnHero,
                    modifier = Modifier.size(ListenIcon),
                )
            }
        }
    }
}

@Composable
private fun SoundBars() {
    val transition = rememberInfiniteTransition(label = "SoundBars")
    val delays = listOf(0, 120, 240)
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        delays.forEach { delay ->
            val height by transition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        tween(durationMillis = 360, delayMillis = delay),
                        RepeatMode.Reverse,
                    ),
                label = "Bar$delay",
            )
            Box(
                modifier =
                    Modifier
                        .width(6.dp)
                        .height(26.dp * height)
                        .background(OnHero, CircleShape),
            )
        }
    }
}

/** How one word of the sentence shows: its letters, their color, and the tint behind them. */
private data class SlotLook(
    val text: String,
    val color: Color,
    val fill: Color = Color.Transparent,
)

/**
 * The sentence frame: one line per letter. While typing it mirrors what was typed, with the word
 * being written on a tint; after a check right words turn green and wrong ones red; the answer
 * fills it at the end.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordSlots(
    skeleton: DictationSkeleton,
    state: DictationPlayUiState,
) {
    val typed = state.typed.trimStart()
    val typedWords = remember(typed) { typed.split(Regex("\\s+")) }
    val answerWords =
        remember(state.correctText, state.checkedWords) {
            state.checkedWords
                .map { it.text }
                .ifEmpty { state.correctText.split(" ").filter { it.isNotEmpty() } }
        }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val room = maxWidth
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            skeleton.words.forEachIndexed { index, slot ->
                val checked = state.checkedWords.getOrNull(index)
                val look =
                    when {
                        state.phase == SentencePhase.PASSED ->
                            SlotLook(answerWords.getOrNull(index).orEmpty(), MintTone.content)
                        state.phase == SentencePhase.REVEALED ->
                            SlotLook(answerWords.getOrNull(index).orEmpty(), OceanicInk)
                        checked?.status == WordStatus.CORRECT ->
                            SlotLook(checked.text, MintTone.content)
                        checked != null ->
                            SlotLook(
                                text = checked.typed.orEmpty(),
                                color = BlushTone.content,
                                fill = BlushTone.container,
                            )
                        index == typedWords.lastIndex ->
                            SlotLook(typedWords[index], OceanicInk, SkyTone.container)
                        else -> SlotLook(typedWords.getOrNull(index).orEmpty(), OceanicInk)
                    }
                WordSlot(slot = slot, look = look, room = room)
            }
        }
    }
}

/** Letters over their lines. A word too long for the row shrinks to fit [room]. */
@Composable
private fun WordSlot(
    slot: SkeletonWord,
    look: SlotLook,
    room: Dp,
) {
    val style = MaterialTheme.typography.titleLarge
    val letters = maxOf(slot.length, look.text.length, 1)
    val density = LocalDensity.current
    val wanted = with(density) { (style.fontSize * LETTER_WIDTH).toDp() }
    val fitting = (room - PunctuationRoom) / letters
    val cell = minOf(wanted, fitting)
    val fontSize = with(density) { (cell / LETTER_WIDTH).toSp() }
    val line = if (look.text.isEmpty()) SubtleBorder else look.color
    Row(
        modifier =
            Modifier
                .background(look.fill, SlotShape)
                .padding(horizontal = Spacing.xs)
                .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.Bottom,
    ) {
        if (slot.before.isNotEmpty()) PunctuationText(slot.before)
        Row(modifier = Modifier.clearAndSetSemantics { text = AnnotatedString(look.text) }) {
            repeat(letters) { index ->
                Text(
                    text = look.text.getOrNull(index)?.toString() ?: " ",
                    style = style.copy(fontSize = fontSize, fontWeight = FontWeight.Bold),
                    color = look.color,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier =
                        Modifier
                            .width(cell)
                            .drawBehind {
                                val stroke = LineStroke.toPx()
                                val gap = Dimens.borderHairline.toPx()
                                drawLine(
                                    color = line,
                                    start = Offset(gap, size.height - stroke / 2),
                                    end = Offset(size.width - gap, size.height - stroke / 2),
                                    strokeWidth = stroke,
                                )
                            }.padding(bottom = Spacing.xs),
                )
            }
        }
        if (slot.after.isNotEmpty()) PunctuationText(slot.after)
    }
}

@Composable
private fun PunctuationText(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleMedium, color = InkSoft)
}

@Composable
private fun AnswerField(
    state: DictationPlayUiState,
    actions: DictationPlayActions,
) {
    // Local value so a hint that rewrites the text puts the cursor at its end.
    var value by remember {
        mutableStateOf(TextFieldValue(state.typed, TextRange(state.typed.length)))
    }
    LaunchedEffect(state.typed) {
        if (state.typed != value.text) {
            value = TextFieldValue(state.typed, TextRange(state.typed.length))
        }
    }
    val colors = LocalToeicColors.current
    OutlinedTextField(
        value = value,
        onValueChange = {
            value = it
            actions.onTypedChange(it.text)
        },
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.dictation_label_type_here)) },
        shape = MaterialTheme.shapes.small,
        textStyle = MaterialTheme.typography.bodyLarge,
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done,
            ),
        keyboardActions = KeyboardActions(onDone = { actions.onCheck() }),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.card,
                unfocusedContainerColor = colors.card,
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.line,
            ),
    )
}

/** Three ways out of a hard word, from a small push to the whole sentence. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HintKeys(
    state: DictationPlayUiState,
    actions: DictationPlayActions,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        SecondaryButton(
            text = stringResource(R.string.dictation_action_hint_letter),
            onClick = { actions.onHint(HintMode.FIRST_LETTER) },
            enabled = !state.isHinting,
            compact = true,
            modifier = Modifier.weight(1f),
            leadingIcon = { SmallIcon(R.drawable.ic_lightbulb) },
        )
        SecondaryButton(
            text = stringResource(R.string.dictation_action_hint_word),
            onClick = { actions.onHint(HintMode.REVEAL_WORD) },
            enabled = !state.isHinting,
            compact = true,
            modifier = Modifier.weight(1f),
            leadingIcon = { SmallIcon(R.drawable.ic_eye) },
        )
        SecondaryButton(
            text = stringResource(R.string.dictation_label_answer),
            onClick = actions.onReveal,
            enabled = state.canReveal,
            compact = true,
            modifier = Modifier.weight(1f),
            leadingIcon = { SmallIcon(R.drawable.ic_file_text) },
        )
    }
}

/** What Oysteic says about the last check. A screen reader hears it as soon as it appears. */
@Composable
private fun Feedback(state: DictationPlayUiState) {
    val isPassed = state.phase == SentencePhase.PASSED
    val rightWords = state.checkedWords.count { it.status == WordStatus.CORRECT }
    val (title, body) =
        when {
            isPassed && state.needsCleanPass ->
                stringResource(R.string.dictation_msg_correct) to
                    stringResource(R.string.dictation_msg_needs_clean)
            isPassed && state.attempts == 1 && state.hints == 0 ->
                stringResource(R.string.dictation_msg_clean) to null
            isPassed -> stringResource(R.string.dictation_msg_correct) to null
            state.phase == SentencePhase.REVEALED ->
                stringResource(R.string.dictation_title_revealed) to
                    stringResource(R.string.dictation_msg_revealed)
            state.checkedWords.isNotEmpty() ->
                stringResource(
                    if (rightWords * 2 >= state.checkedWords.size) {
                        R.string.dictation_title_nearly
                    } else {
                        R.string.dictation_title_wrong
                    },
                ) to
                    stringResource(
                        R.string.dictation_msg_wrong,
                        rightWords,
                        state.checkedWords.size,
                    )
            else -> return
        }
    Row(
        modifier =
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
            },
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MascotView(
            mascotResId = if (isPassed) R.drawable.oy2_success else R.drawable.oy2_warm,
            size = FeedbackMascot,
            isFloating = false,
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = if (isPassed) MintTone.content else OceanicInk,
            )
            if (body != null) {
                Text(text = body, style = MaterialTheme.typography.bodyMedium, color = InkSoft)
            }
        }
    }
}

@Composable
private fun SentenceActions(
    state: DictationPlayUiState,
    actions: DictationPlayActions,
) {
    val next = state.sentences.nextPending(state.index)
    val finishesStage =
        if (state.isReplay) {
            state.index == state.sentences.lastIndex
        } else {
            next < 0 && state.sentences.all { it.done }
        }
    val nextLabel =
        stringResource(
            if (finishesStage) R.string.dictation_action_finish else R.string.dictation_action_next,
        )
    when (state.phase) {
        SentencePhase.TYPING ->
            PrimaryButton(
                text = stringResource(R.string.dictation_action_check),
                onClick = actions.onCheck,
                enabled = state.canCheck,
                isLoading = state.isChecking,
                modifier = Modifier.fillMaxWidth(),
            )
        SentencePhase.PASSED ->
            PrimaryButton(
                text =
                    if (state.needsCleanPass) {
                        stringResource(R.string.dictation_action_write_again)
                    } else {
                        nextLabel
                    },
                onClick = if (state.needsCleanPass) actions.onWriteAgain else actions.onNext,
                modifier = Modifier.fillMaxWidth(),
            )
        SentencePhase.REVEALED ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.smd)) {
                // Another open sentence can be written meanwhile; this one stays to do.
                if (state.isReplay || (next >= 0 && next != state.index)) {
                    SecondaryButton(
                        text = nextLabel,
                        onClick = actions.onNext,
                        modifier = Modifier.weight(1f),
                    )
                }
                PrimaryButton(
                    text = stringResource(R.string.dictation_action_write_again),
                    onClick = actions.onWriteAgain,
                    modifier = Modifier.weight(1f),
                )
            }
    }
}

@Composable
private fun SmallIcon(
    @DrawableRes iconRes: Int,
) {
    Icon(
        painter = painterResource(iconRes),
        contentDescription = null,
        modifier = Modifier.size(Dimens.iconSm),
    )
}

/** Keywords (gated until the first check from level 3), then the answer with IPA and grammar. */
@Composable
private fun SupportPanel(
    state: DictationPlayUiState,
    modifier: Modifier = Modifier,
) {
    val skeleton = state.skeleton ?: return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        if (!state.showSupport) {
            Text(
                text = stringResource(R.string.dictation_msg_support_gated),
                style = AppTextStyles.Caption,
                color = InkSoft,
            )
            return@Column
        }
        if (state.phase != SentencePhase.TYPING) {
            SupportCard(stringResource(R.string.dictation_label_answer)) {
                Text(
                    text = state.correctText,
                    style = MaterialTheme.typography.titleMedium,
                    color = OceanicInk,
                )
                if (skeleton.ipa.isNotBlank()) {
                    Text(text = skeleton.ipa, style = AppTextStyles.Caption, color = InkSoft)
                }
            }
        }
        if (skeleton.keywords.isNotEmpty()) {
            SupportCard(stringResource(R.string.dictation_label_keywords)) {
                skeleton.keywords.forEach { KeywordRow(it) }
            }
        }
        if (state.phase != SentencePhase.TYPING && skeleton.notes.isNotEmpty()) {
            SupportCard(stringResource(R.string.dictation_label_notes)) {
                skeleton.notes.forEach { NoteRow(it) }
            }
        }
    }
}

@Composable
private fun SupportCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    ToeicCard(
        modifier = Modifier.fillMaxWidth(),
        raised = false,
        contentPadding = PaddingValues(Spacing.smd),
        itemSpacing = Spacing.sm,
    ) {
        Text(
            text = title,
            style = AppTextStyles.SectionTitle,
            color = OceanicInk,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

@Composable
private fun KeywordRow(keyword: DictationKeyword) {
    WordLines(word = keyword.word, ipa = keyword.ipa, meaning = keyword.meaning)
}

/** A word with its sound beside it and its meaning below. */
@Composable
private fun WordLines(
    word: String,
    ipa: String,
    meaning: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text =
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(word) }
                    if (ipa.isNotBlank()) append("  $ipa")
                },
            style = MaterialTheme.typography.bodyLarge,
            color = OceanicInk,
        )
        if (meaning.isNotBlank()) {
            Text(text = meaning, style = MaterialTheme.typography.bodyMedium, color = InkSoft)
        }
    }
}

@Composable
private fun NoteRow(note: DictationNote) {
    Column {
        Text(text = note.text, style = MaterialTheme.typography.titleSmall, color = AccentBlue)
        Text(text = note.explanation, style = AppTextStyles.Caption, color = InkSoft)
    }
}

/** Basic mode: the new words of the next few sentences, each on a card that reads it aloud. */
@Composable
private fun InterludeWords(words: List<DictationVocabWord>) {
    val speaker = rememberWordSpeaker()
    Column {
        Text(
            text = stringResource(R.string.dictation_title_interlude),
            style = MaterialTheme.typography.headlineMedium,
            color = OceanicInk,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.dictation_body_interlude, words.size),
            style = MaterialTheme.typography.bodyMedium,
            color = InkSoft,
        )
    }
    words.forEach { word -> InterludeWord(word = word, onListen = { speaker.speak(word.word) }) }
    MascotTip(
        text = stringResource(R.string.dictation_tip_interlude),
        mascotResId = R.drawable.oy2_listening,
    )
}

@Composable
private fun InterludeWord(
    word: DictationVocabWord,
    onListen: () -> Unit,
) {
    ToeicCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.smd),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = word.word,
                    style = MaterialTheme.typography.headlineMedium,
                    color = OceanicInk,
                )
                val sound =
                    listOf(
                        word.ipa,
                        word.partOfSpeech,
                    ).filter { it.isNotBlank() }.joinToString(" · ")
                if (sound.isNotEmpty()) {
                    Text(
                        text = sound,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSoft,
                    )
                }
                if (word.meaning.isNotBlank()) {
                    Text(
                        text = word.meaning,
                        style = MaterialTheme.typography.titleMedium,
                        color = OceanicInk,
                    )
                }
            }
            ToeicIconButton(
                onClick = onListen,
                contentDescription = stringResource(R.string.dictation_cd_listen_word, word.word),
            ) {
                Icon(painter = painterResource(R.drawable.ic_volume), contentDescription = null)
            }
        }
    }
}

/** The stage is over: stars, the score and where to go next. */
@Composable
private fun FinishCard(
    finish: DictationFinish,
    actions: DictationPlayActions,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        StarRow(count = finish.stars, size = FinishStar)
        MascotView(
            mascotResId =
                if (finish.stars == MAX_STARS) R.drawable.oy2_success else R.drawable.oy2_cheer,
            size = FinishMascot,
        )
        ToeicCard(modifier = Modifier.widthIn(max = Dimens.formMaxWidth).fillMaxWidth()) {
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                StatTile(
                    value = "${finish.cleanCount}/${finish.total}",
                    label = stringResource(R.string.dictation_label_clean),
                    tone = MintTone,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                StatTile(
                    value = "${finish.cleanCount * PERCENT / finish.total.coerceAtLeast(1)}%",
                    label = stringResource(R.string.dictation_label_accuracy),
                    tone = SkyTone,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                StatTile(
                    value = finish.minutes.toString(),
                    label = stringResource(R.string.dictation_label_minutes),
                    tone = PeachTone,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
            PrimaryButton(
                text = stringResource(R.string.dictation_action_back_to_map),
                onClick = actions.onBackClick,
                modifier = Modifier.fillMaxWidth(),
            )
            SecondaryButton(
                text = stringResource(R.string.dictation_action_play_again),
                onClick = actions.onPlayAgain,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private val PreviewSkeleton =
    DictationSkeleton(
        words =
            listOf(
                SkeletonWord("", 3, ""),
                SkeletonWord("", 7, ""),
                SkeletonWord("", 3, ""),
                SkeletonWord("", 4, ""),
                SkeletonWord("", 2, ""),
                SkeletonWord("", 3, ""),
                SkeletonWord("", 7, "."),
            ),
        translation = "Những quả chuối được bán trong làng.",
        keywords = listOf(DictationKeyword("village", "làng", "noun", "/ˈvɪlɪdʒ/")),
        ipa = "/ðə bəˈnɑːnəz ɑː səʊld ɪn ðə ˈvɪlɪdʒ/",
        notes = listOf(DictationNote("are sold", "Bị động thì hiện tại đơn: are + V3.")),
    )

private fun previewState(
    phase: SentencePhase = SentencePhase.TYPING,
    checked: Boolean = false,
) = DictationPlayUiState(
    level = 1,
    stage = 3,
    mode = DictationMode.BASIC,
    isLoading = false,
    courseTitle = "Đồ ăn được làm ở đâu",
    isGuest = !checked,
    sentences =
        (1..12).map {
            SentenceSlot(
                it,
                it,
                unlocked = it <= 4,
                done = it < 3,
                clean =
                    it == 1,
            )
        },
    index = 2,
    skeleton = PreviewSkeleton,
    typed = "The bananas is sold",
    attempts = if (checked) 1 else 0,
    phase = phase,
    checkedWords =
        if (checked || phase != SentencePhase.TYPING) {
            listOf(
                CheckedWord("The", WordStatus.CORRECT, null),
                CheckedWord("bananas", WordStatus.CORRECT, null),
                CheckedWord("are", WordStatus.WRONG, "is"),
                CheckedWord("sold", WordStatus.CORRECT, null),
                CheckedWord("in", WordStatus.MISSING, ""),
                CheckedWord("the", WordStatus.MISSING, ""),
                CheckedWord("village", WordStatus.MISSING, ""),
            )
        } else {
            emptyList()
        },
    correctText =
        if (checked ||
            phase != SentencePhase.TYPING
        ) {
            "The bananas are sold in the village"
        } else {
            ""
        },
)

@ScreenPreviews
@Composable
private fun DictationPlayTypingPreview() {
    PreviewTheme {
        DictationPlayScreen(
            state = previewState(),
            actions = DictationPlayActions(),
        )
    }
}

@ScreenPreviews
@Composable
private fun DictationPlayCheckedPreview() {
    PreviewTheme {
        DictationPlayScreen(state = previewState(checked = true), actions = DictationPlayActions())
    }
}

@Preview(name = "Tablet passed", widthDp = 1024, heightDp = 768)
@Composable
private fun DictationPlayTabletPreview() {
    PreviewTheme {
        DictationPlayScreen(
            state = previewState(phase = SentencePhase.PASSED),
            actions = DictationPlayActions(),
            windowWidth = WindowWidth.EXPANDED,
        )
    }
}

@Preview(name = "Interlude", widthDp = 380, heightDp = 800)
@Composable
private fun DictationPlayInterludePreview() {
    PreviewTheme {
        DictationPlayScreen(
            state =
                previewState().copy(
                    interlude =
                        listOf(
                            DictationVocabWord("banana", "quả chuối", "noun", "/bəˈnɑːnə/", 1),
                            DictationVocabWord("sell", "bán", "verb", "/sel/", 1),
                        ),
                ),
            actions = DictationPlayActions(),
        )
    }
}

@ScreenPreviews
@Composable
private fun DictationPlayFinishPreview() {
    PreviewTheme {
        DictationPlayScreen(
            state =
                previewState().copy(
                    finished =
                        DictationFinish(
                            stars = 2,
                            cleanCount = 15,
                            total = 28,
                            minutes = 12,
                        ),
                ),
            actions = DictationPlayActions(),
        )
    }
}

@Preview(name = "Loading", widthDp = 380, heightDp = 640)
@Composable
private fun DictationPlayLoadingPreview() {
    PreviewTheme {
        DictationPlayScreen(
            state = DictationPlayUiState(1, 1, DictationMode.BASIC),
            actions = DictationPlayActions(),
        )
    }
}

@Preview(name = "Error", widthDp = 380, heightDp = 640)
@Composable
private fun DictationPlayErrorPreview() {
    PreviewTheme {
        DictationPlayScreen(
            state =
                DictationPlayUiState(
                    1,
                    1,
                    DictationMode.BASIC,
                    isLoading = false,
                    error = AppError.ServerUnreachable,
                ),
            actions = DictationPlayActions(),
        )
    }
}

@Preview(name = "Empty", widthDp = 380, heightDp = 640)
@Composable
private fun DictationPlayEmptyPreview() {
    PreviewTheme {
        DictationPlayScreen(
            state = DictationPlayUiState(1, 1, DictationMode.BASIC, isLoading = false),
            actions = DictationPlayActions(),
        )
    }
}

package com.toeicspace.android.feature.dictation.presentation.play

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CoralBadge
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.JournalPaper
import com.toeicspace.android.core.ui.theme.LevelDotOff
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.NightSea
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.PearlPaper
import com.toeicspace.android.core.ui.theme.PlayfairDisplay
import com.toeicspace.android.core.ui.theme.SeaDeep
import com.toeicspace.android.core.ui.theme.SeaTurquoise
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SunlitGold
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.dictation.domain.CheckedWord
import com.toeicspace.android.feature.dictation.domain.DictationKeyword
import com.toeicspace.android.feature.dictation.domain.DictationMode
import com.toeicspace.android.feature.dictation.domain.DictationNote
import com.toeicspace.android.feature.dictation.domain.DictationSkeleton
import com.toeicspace.android.feature.dictation.domain.DictationVocabWord
import com.toeicspace.android.feature.dictation.domain.DictationVoice
import com.toeicspace.android.feature.dictation.domain.HintMode
import com.toeicspace.android.feature.dictation.domain.SkeletonWord
import com.toeicspace.android.feature.dictation.domain.WordStatus
import com.toeicspace.android.feature.dictation.presentation.components.PixelShape
import com.toeicspace.android.feature.dictation.presentation.components.PixelStars
import com.toeicspace.android.feature.vocabulary.presentation.components.VocabularyTopBar
import com.toeicspace.android.feature.vocabulary.presentation.components.rememberWordSpeaker
import com.toeicspace.android.feature.vocabulary.presentation.flashcard.NotebookPage

private val PageMaxWidth = 1000.dp
private val PhoneMaxWidth = 640.dp

/** Text starts past the notebook's coral margin line. */
private val PageStart = Spacing.xl + Spacing.md
private val SlotTile = 32.dp
private val LetterWidth = 9.dp
private val PlayButtonSize = 64.dp
private val FinishMascot = 120.dp
private const val SUPPORT_WEIGHT = 0.8f
private const val NOTEBOOK_WEIGHT = 1.2f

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
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.img_splash_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                VocabularyTopBar(
                    title =
                        stringResource(R.string.dictation_label_level, state.level) + " · " +
                            stringResource(R.string.dictation_label_stage, state.stage),
                    onBackClick = actions.onBackClick,
                    trailing = {
                        if (state.voices.isNotEmpty()) {
                            VoiceMenu(state.voices, state.voice, actions.onVoiceSelect)
                        }
                    },
                )
            },
        ) { padding ->
            Box(
                modifier = Modifier.fillMaxSize().padding(padding).imePadding(),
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
}

@Composable
private fun PlayContent(
    state: DictationPlayUiState,
    actions: DictationPlayActions,
    windowWidth: WindowWidth,
) {
    val wide = windowWidth.isAtLeastMedium
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .widthIn(max = if (wide) PageMaxWidth else PhoneMaxWidth)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.md)
                .padding(bottom = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        SentenceStrip(state = state, onSelect = actions.onSentenceSelect)
        if (state.isGuest) GuestBanner(onSignInClick = actions.onSignInClick)
        val finished = state.finished
        val interlude = state.interlude
        when {
            finished != null -> FinishCard(state.stage, finished, actions)
            interlude != null -> InterludeCard(interlude, actions.onInterludeDone)
            wide ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    SentenceCard(state, actions, Modifier.weight(NOTEBOOK_WEIGHT))
                    SupportPanel(state, Modifier.weight(SUPPORT_WEIGHT))
                }
            else -> {
                SentenceCard(state, actions)
                SupportPanel(state)
            }
        }
    }
}

/** The stage's sentences as pixel tiles: gold = clean, sea = done, outlined = here, grey = shut. */
@Composable
private fun SentenceStrip(
    state: DictationPlayUiState,
    onSelect: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.index) {
        listState.animateScrollToItem((state.index - 2).coerceAtLeast(0))
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            text =
                stringResource(
                    R.string.dictation_label_sentence_of,
                    state.index + 1,
                    state.sentences.size,
                ) +
                    " · " +
                    stringResource(
                        R.string.dictation_label_sentences_progress,
                        state.doneCount,
                        state.sentences.size,
                    ),
            style = AppTextStyles.KickerLabel,
            color = OnHero,
        )
        LazyRow(state = listState, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            itemsIndexed(state.sentences, key = { _, slot -> slot.id }) { i, slot ->
                val isCurrent = i == state.index
                val fill =
                    when {
                        slot.done && slot.clean -> SunlitGold
                        slot.done -> SeaTurquoise
                        slot.unlocked -> JournalPaper
                        else -> LevelDotOff
                    }
                val shape = PixelShape(step = 2.dp)
                val description = stringResource(R.string.dictation_cd_sentence, slot.number)
                Box(
                    modifier =
                        Modifier
                            .size(SlotTile)
                            .background(fill, shape)
                            .border(
                                BorderStroke(
                                    if (isCurrent) 3.dp else Dimens.borderHairline,
                                    if (isCurrent) NightSea else CardBorder,
                                ),
                                shape,
                            ).clickable(enabled = slot.unlocked, role = Role.Button) { onSelect(i) }
                            .semantics { contentDescription = description },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = slot.number.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (slot.done) NightSea else InkSoft,
                    )
                }
            }
        }
    }
}

@Composable
private fun GuestBanner(onSignInClick: () -> Unit) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(PeachTone.container, MaterialTheme.shapes.small)
                .padding(start = Spacing.md, end = Spacing.xs),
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

@Composable
private fun VoiceMenu(
    voices: List<DictationVoice>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        ToeicIconButton(
            onClick = { open = true },
            contentDescription = stringResource(R.string.dictation_cd_voice),
        ) {
            Icon(painter = painterResource(R.drawable.ic_headphones), contentDescription = null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            voices.forEach { voice ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text =
                                stringResource(
                                    R.string.dictation_label_voice,
                                    voice.name,
                                    voice.genderLabel,
                                    voice.accentLabel,
                                ),
                            fontWeight =
                                if (voice.key ==
                                    selected
                                ) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                },
                        )
                    },
                    leadingIcon = {
                        if (voice.key == selected) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                            )
                        }
                    },
                    onClick = {
                        open = false
                        onSelect(voice.key)
                    },
                )
            }
        }
    }
}

@Composable
private fun SentenceCard(
    state: DictationPlayUiState,
    actions: DictationPlayActions,
    modifier: Modifier = Modifier,
) {
    NotebookPage(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier =
                Modifier.padding(
                    start = PageStart,
                    end = Spacing.md,
                    top = Spacing.lg,
                    bottom = Spacing.md,
                ),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = state.courseTitle.ifBlank { stringResource(R.string.dictation_title) },
                    style = AppTextStyles.HeroTagline,
                    color = CoralBadge,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
                if (state.attempts >
                    0
                ) {
                    Counter(stringResource(R.string.dictation_label_attempts, state.attempts))
                }
                if (state.hints > 0) {
                    Spacer(Modifier.width(Spacing.xs))
                    Counter(stringResource(R.string.dictation_label_hints_used, state.hints))
                }
            }
            ListenControls(
                isPlaying = state.isPlaying,
                onPlay = actions.onPlay,
                onPlaySlow = actions.onPlaySlow,
            )
            val skeleton = state.skeleton
            when {
                state.skeletonError != null ->
                    ErrorState(
                        error = state.skeletonError,
                        onRetry = actions.onRetrySentence,
                        fullScreen = false,
                    )
                skeleton == null ->
                    Box(
                        Modifier.fillMaxWidth().height(SlotTile * 2),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(Dimens.progressSm),
                            strokeWidth = Dimens.strokeThin,
                        )
                    }
                else -> {
                    WordSlots(skeleton = skeleton, state = state)
                    if (state.phase == SentencePhase.TYPING) {
                        AnswerField(state = state, actions = actions)
                    }
                    Feedback(state)
                    SentenceActions(state, actions)
                }
            }
        }
    }
}

@Composable
private fun Counter(text: String) {
    Text(
        text = text,
        style = AppTextStyles.Caption,
        color = SkyTone.content,
        modifier =
            Modifier
                .background(SkyTone.container, PixelShape(step = 2.dp))
                .padding(horizontal = Spacing.sm, vertical = Spacing.space2),
    )
}

/** A big round "listen" button with pixel sound bars while playing, and the slow replay. */
@Composable
private fun ListenControls(
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onPlaySlow: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        val listening = stringResource(R.string.dictation_cd_listening)
        val listen = stringResource(R.string.dictation_action_listen)
        Box(
            modifier =
                Modifier
                    .size(PlayButtonSize)
                    .background(SeaDeep, PixelShape(step = 5.dp))
                    .border(BorderStroke(3.dp, NightSea), PixelShape(step = 5.dp))
                    .clickable(role = Role.Button, onClick = onPlay)
                    .semantics { contentDescription = if (isPlaying) listening else listen },
            contentAlignment = Alignment.Center,
        ) {
            if (isPlaying) {
                SoundBars()
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_volume),
                    contentDescription = null,
                    tint = OnHero,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        SecondaryButton(
            text = stringResource(R.string.dictation_action_slow),
            onClick = onPlaySlow,
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_snail),
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSm),
                )
            },
        )
    }
}

@Composable
private fun SoundBars() {
    val transition = rememberInfiniteTransition(label = "SoundBars")
    val phases = listOf(0, 120, 240)
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        phases.forEach { delay ->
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
                        .background(SunlitGold),
            )
        }
    }
}

/**
 * The sentence frame: one slot per word, as wide as its letters. While typing it mirrors what was
 * typed; after a check right words turn green and wrong ones red; the answer fills it at the end.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordSlots(
    skeleton: DictationSkeleton,
    state: DictationPlayUiState,
) {
    val typedWords =
        remember(state.typed) {
            state.typed
                .trim()
                .split(Regex("\\s+"))
                .filter { it.isNotEmpty() }
        }
    val answerWords =
        remember(state.correctText, state.checkedWords) {
            state.checkedWords
                .map {
                    it.text
                }.ifEmpty { state.correctText.split(" ").filter { it.isNotEmpty() } }
        }
    val showAnswer = state.phase != SentencePhase.TYPING
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        skeleton.words.forEachIndexed { i, slot ->
            val checked = state.checkedWords.getOrNull(i)
            val slotState =
                when {
                    showAnswer ->
                        SlotState(
                            text = answerWords.getOrNull(i).orEmpty(),
                            color =
                                if (state.phase ==
                                    SentencePhase.PASSED
                                ) {
                                    MintTone.content
                                } else {
                                    OceanicInk
                                },
                        )
                    checked?.status == WordStatus.CORRECT ->
                        SlotState(
                            checked.text,
                            MintTone.content,
                        )
                    checked != null && !checked.typed.isNullOrBlank() ->
                        SlotState(checked.typed, BlushTone.content, strike = true)
                    checked != null -> SlotState("", BlushTone.content, dashed = true)
                    else -> SlotState(typedWords.getOrNull(i).orEmpty(), OceanicInk)
                }
            WordSlot(slot = slot, state = slotState)
        }
    }
}

private data class SlotState(
    val text: String,
    val color: Color,
    val strike: Boolean = false,
    val dashed: Boolean = false,
)

@Composable
private fun WordSlot(
    slot: SkeletonWord,
    state: SlotState,
) {
    val lineColor = state.color.copy(alpha = 0.6f)
    Row(verticalAlignment = Alignment.Bottom) {
        if (slot.before.isNotEmpty()) PunctuationText(slot.before)
        Text(
            text = state.text,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = PlayfairDisplay),
            color = state.color,
            textDecoration = if (state.strike) TextDecoration.LineThrough else null,
            modifier =
                Modifier
                    .widthIn(min = LetterWidth * slot.length.coerceAtLeast(1))
                    .drawBehind {
                        val y = size.height - 1.dp.toPx()
                        drawLine(
                            color = lineColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = Dimens.strokeThin.toPx(),
                            pathEffect =
                                if (state.dashed) {
                                    PathEffect.dashPathEffect(
                                        floatArrayOf(8f, 6f),
                                    )
                                } else {
                                    null
                                },
                        )
                    }.padding(bottom = Spacing.xs),
        )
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
        mutableStateOf(
            TextFieldValue(state.typed, TextRange(state.typed.length)),
        )
    }
    LaunchedEffect(state.typed) {
        if (state.typed !=
            value.text
        ) {
            value = TextFieldValue(state.typed, TextRange(state.typed.length))
        }
    }
    OutlinedTextField(
        value = value,
        onValueChange = {
            value = it
            actions.onTypedChange(it.text)
        },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.dictation_label_type_here)) },
        minLines = 2,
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
                focusedContainerColor = JournalPaper,
                unfocusedContainerColor = JournalPaper,
            ),
    )
}

@Composable
private fun Feedback(state: DictationPlayUiState) {
    val (text, tone) =
        when {
            state.phase == SentencePhase.PASSED && state.needsCleanPass ->
                stringResource(R.string.dictation_msg_needs_clean) to PeachTone
            state.phase == SentencePhase.PASSED && state.attempts == 1 && state.hints == 0 ->
                stringResource(R.string.dictation_msg_clean) to MintTone
            state.phase == SentencePhase.PASSED ->
                stringResource(R.string.dictation_msg_correct) to
                    MintTone
            state.phase == SentencePhase.REVEALED ->
                stringResource(R.string.dictation_msg_revealed) to
                    SkyTone
            state.checkedWords.isNotEmpty() ->
                stringResource(R.string.dictation_msg_wrong) to
                    BlushTone
            else -> return
        }
    Text(
        text = text,
        style = AppTextStyles.Caption,
        color = tone.content,
        modifier =
            Modifier
                .fillMaxWidth()
                .background(tone.container, PixelShape(step = 3.dp))
                .padding(horizontal = Spacing.smd, vertical = Spacing.sm),
    )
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
            next < 0 &&
                state.sentences.all { it.done }
        }
    val nextLabel =
        stringResource(
            if (finishesStage) R.string.dictation_action_finish else R.string.dictation_action_next,
        )
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        when (state.phase) {
            SentencePhase.TYPING -> {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    HintMenu(enabled = !state.isHinting, onHint = actions.onHint)
                    if (state.canReveal) {
                        SecondaryButton(
                            text = stringResource(R.string.dictation_action_reveal),
                            onClick = actions.onReveal,
                            leadingIcon = { SmallIcon(R.drawable.ic_eye) },
                        )
                    }
                }
                PrimaryButton(
                    text = stringResource(R.string.dictation_action_check),
                    onClick = actions.onCheck,
                    enabled = state.canCheck,
                    isLoading = state.isChecking,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SentencePhase.PASSED ->
                if (state.needsCleanPass) {
                    PrimaryButton(
                        text = stringResource(R.string.dictation_action_write_again),
                        onClick = actions.onWriteAgain,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    PrimaryButton(
                        text = nextLabel,
                        onClick = actions.onNext,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            SentencePhase.REVEALED -> {
                PrimaryButton(
                    text = stringResource(R.string.dictation_action_write_again),
                    onClick = actions.onWriteAgain,
                    modifier = Modifier.fillMaxWidth(),
                )
                // Another open sentence can be written meanwhile; this one stays to do.
                if (state.isReplay || (next >= 0 && next != state.index)) {
                    SecondaryButton(
                        text = nextLabel,
                        onClick = actions.onNext,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallIcon(res: Int) {
    Icon(
        painter = painterResource(res),
        contentDescription = null,
        modifier = Modifier.size(Dimens.iconSm),
    )
}

@Composable
private fun HintMenu(
    enabled: Boolean,
    onHint: (HintMode) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        SecondaryButton(
            text = stringResource(R.string.dictation_label_hint),
            onClick = { open = true },
            enabled = enabled,
            isLoading = !enabled,
            leadingIcon = { SmallIcon(R.drawable.ic_lightbulb) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.dictation_action_hint_letter)) },
                onClick = {
                    open = false
                    onHint(HintMode.FIRST_LETTER)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.dictation_action_hint_word)) },
                onClick = {
                    open = false
                    onHint(HintMode.REVEAL_WORD)
                },
            )
        }
    }
}

/** Meaning and keywords (gated until the first check from level 3), then IPA and grammar notes. */
@Composable
private fun SupportPanel(
    state: DictationPlayUiState,
    modifier: Modifier = Modifier,
) {
    val skeleton = state.skeleton ?: return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (!state.showSupport) {
            PaperNote {
                Text(
                    stringResource(R.string.dictation_msg_support_gated),
                    style = AppTextStyles.Caption,
                    color = InkSoft,
                )
            }
            return@Column
        }
        if (skeleton.translation.isNotBlank()) {
            PaperNote {
                Label(stringResource(R.string.dictation_label_meaning))
                Text(
                    text = skeleton.translation,
                    style = MaterialTheme.typography.bodyLarge,
                    color = OceanicInk,
                )
            }
        }
        if (skeleton.keywords.isNotEmpty()) {
            PaperNote {
                Label(stringResource(R.string.dictation_label_keywords))
                skeleton.keywords.forEach { KeywordRow(it) }
            }
        }
        if (state.phase != SentencePhase.TYPING) {
            if (skeleton.ipa.isNotBlank()) {
                PaperNote {
                    Label(stringResource(R.string.dictation_label_answer))
                    Text(
                        text = state.correctText,
                        style = MaterialTheme.typography.titleMedium,
                        color = OceanicInk,
                    )
                    Text(text = skeleton.ipa, style = AppTextStyles.Caption, color = InkSoft)
                }
            }
            if (skeleton.notes.isNotEmpty()) {
                PaperNote {
                    Label(stringResource(R.string.dictation_label_notes))
                    skeleton.notes.forEach { NoteRow(it) }
                }
            }
        }
    }
}

@Composable
private fun PaperNote(content: @Composable () -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(PearlPaper, MaterialTheme.shapes.small)
                .border(BorderStroke(Dimens.borderHairline, CardBorder), MaterialTheme.shapes.small)
                .padding(Spacing.smd),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) { content() }
}

@Composable
private fun Label(text: String) {
    Text(text = text, style = AppTextStyles.HeroTagline, color = CoralBadge)
}

@Composable
private fun KeywordRow(keyword: DictationKeyword) {
    Text(
        text =
            listOf(keyword.word, keyword.ipa, keyword.meaning)
                .filter {
                    it.isNotBlank()
                }.joinToString(" · "),
        style = MaterialTheme.typography.bodyMedium,
        color = OceanicInk,
    )
}

@Composable
private fun NoteRow(note: DictationNote) {
    Column {
        Text(text = note.text, style = MaterialTheme.typography.titleSmall, color = SeaDeep)
        Text(text = note.explanation, style = AppTextStyles.Caption, color = InkSoft)
    }
}

/** Basic mode: the new words of the next few sentences, each one read aloud on tap. */
@Composable
private fun InterludeCard(
    words: List<DictationVocabWord>,
    onDone: () -> Unit,
) {
    val speaker = rememberWordSpeaker()
    NotebookPage(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier =
                Modifier.padding(
                    start = PageStart,
                    end = Spacing.md,
                    top = Spacing.lg,
                    bottom = Spacing.md,
                ),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            Text(
                stringResource(R.string.dictation_title_interlude),
                style = AppTextStyles.Editorial,
                color = OceanicInk,
            )
            Text(
                text = stringResource(R.string.dictation_body_interlude, words.size),
                style = AppTextStyles.HeroTagline,
                color = CoralBadge,
            )
            words.forEach { word ->
                val description = stringResource(R.string.dictation_cd_listen_word, word.word)
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { speaker.speak(word.word) }
                            .semantics { contentDescription = description }
                            .padding(vertical = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = word.word,
                            style =
                                MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = PlayfairDisplay,
                                ),
                            color = OceanicInk,
                        )
                        Text(
                            text =
                                listOf(word.ipa, word.partOfSpeech, word.meaning)
                                    .filter {
                                        it.isNotBlank()
                                    }.joinToString(" · "),
                            style = AppTextStyles.Caption,
                            color = InkSoft,
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_volume),
                        contentDescription = null,
                        tint = SeaDeep,
                    )
                }
            }
            PrimaryButton(
                text = stringResource(R.string.dictation_action_start_writing),
                onClick = onDone,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun FinishCard(
    stage: Int,
    finish: DictationFinish,
    actions: DictationPlayActions,
) {
    NotebookPage(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier =
                Modifier.fillMaxWidth().padding(
                    start = PageStart,
                    end = Spacing.md,
                    top = Spacing.lg,
                    bottom = Spacing.lg,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            MascotView(
                mascotResId = if (finish.stars == 3) R.drawable.oy2_proud else R.drawable.oy2_cheer,
                size = FinishMascot,
            )
            Text(
                stringResource(R.string.dictation_title_finish, stage),
                style = AppTextStyles.Editorial,
                color = OceanicInk,
            )
            PixelStars(count = finish.stars, size = 32.dp)
            Text(
                text =
                    stringResource(
                        R.string.dictation_body_finish,
                        finish.cleanCount,
                        finish.total,
                        finish.minutes,
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = InkSoft,
            )
            PrimaryButton(
                text = stringResource(R.string.dictation_action_play_again),
                onClick = actions.onPlayAgain,
                modifier = Modifier.fillMaxWidth(),
            )
            SecondaryButton(
                text = stringResource(R.string.dictation_action_back_to_map),
                onClick = actions.onBackClick,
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

@Preview(name = "Phone typing", widthDp = 380, heightDp = 900)
@Composable
private fun DictationPlayTypingPreview() {
    ToeicSpaceTheme {
        DictationPlayScreen(
            state = previewState(),
            actions = DictationPlayActions(),
        )
    }
}

@Preview(name = "Phone checked", widthDp = 380, heightDp = 900)
@Composable
private fun DictationPlayCheckedPreview() {
    ToeicSpaceTheme {
        DictationPlayScreen(state = previewState(checked = true), actions = DictationPlayActions())
    }
}

@Preview(name = "Tablet passed", widthDp = 1024, heightDp = 768)
@Composable
private fun DictationPlayTabletPreview() {
    ToeicSpaceTheme {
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
    ToeicSpaceTheme {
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

@Preview(name = "Finish", widthDp = 380, heightDp = 800)
@Composable
private fun DictationPlayFinishPreview() {
    ToeicSpaceTheme {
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
    ToeicSpaceTheme {
        DictationPlayScreen(
            state = DictationPlayUiState(1, 1, DictationMode.BASIC),
            actions = DictationPlayActions(),
        )
    }
}

@Preview(name = "Error", widthDp = 380, heightDp = 640)
@Composable
private fun DictationPlayErrorPreview() {
    ToeicSpaceTheme {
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
    ToeicSpaceTheme {
        DictationPlayScreen(
            state = DictationPlayUiState(1, 1, DictationMode.BASIC, isLoading = false),
            actions = DictationPlayActions(),
        )
    }
}

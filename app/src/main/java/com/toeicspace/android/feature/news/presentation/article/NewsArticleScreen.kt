package com.toeicspace.android.feature.news.presentation.article

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.KeepScreenOn
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.ScrollToTopButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalReaderPaper
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.news.domain.NewsArticle
import com.toeicspace.android.feature.news.domain.NewsParagraph
import com.toeicspace.android.feature.news.domain.NewsReadingMode
import com.toeicspace.android.feature.news.domain.NewsVocabularyItem
import com.toeicspace.android.feature.news.domain.ReaderLook
import com.toeicspace.android.feature.news.domain.ReaderStyle
import com.toeicspace.android.feature.news.presentation.components.MetaStrip
import com.toeicspace.android.feature.news.presentation.components.NewsCover
import com.toeicspace.android.feature.news.presentation.components.NewsPaperTheme
import com.toeicspace.android.feature.news.presentation.components.NewsTag
import com.toeicspace.android.feature.news.presentation.components.PaperButton
import com.toeicspace.android.feature.news.presentation.components.PaperRule
import com.toeicspace.android.feature.news.presentation.components.PaperSheet
import com.toeicspace.android.feature.news.presentation.components.PaperTopBar
import com.toeicspace.android.feature.news.presentation.components.PreviewNewsArticle
import com.toeicspace.android.feature.news.presentation.components.PreviewWordLookup
import com.toeicspace.android.feature.news.presentation.components.labelRes
import com.toeicspace.android.feature.news.presentation.components.nameRes
import com.toeicspace.android.feature.news.presentation.components.paperBody
import com.toeicspace.android.feature.news.presentation.components.paperDate
import com.toeicspace.android.feature.news.presentation.components.paperHeadline
import com.toeicspace.android.feature.news.presentation.components.tone
import com.toeicspace.android.feature.vocabulary.presentation.save.SaveWordSignInSheet
import java.time.ZoneId

/** Everything the reader can ask its host to do. */
data class NewsArticleActions(
    val onBackClick: () -> Unit = {},
    val onLibraryClick: () -> Unit = {},
    val onSignInClick: () -> Unit = {},
    val onSignUpClick: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onModeSelect: (NewsReadingMode) -> Unit = {},
    val onLookChange: (ReaderLook) -> Unit = {},
    val onReachedEnd: () -> Unit = {},
    val onRetryComplete: () -> Unit = {},
    val onWordClick: (word: String, context: String?) -> Unit = { _, _ -> },
    val onLookupRetry: () -> Unit = {},
    val onLookupDismiss: () -> Unit = {},
    val onSaveWord: () -> Unit = {},
    val onToggleKnown: (String) -> Unit = {},
    val onSpeak: (String) -> Unit = {},
    val onListenClick: () -> Unit = {},
    val onDictationClick: () -> Unit = {},
)

/** The device's English voice: [canSpeak] is false when it has none. */
data class NewsVoiceState(
    val canSpeak: Boolean = false,
    val isReadingAll: Boolean = false,
)

private enum class ReaderSheet { WORDS, STYLE }

/** A comfortable line length for reading on tablets. */
private val ReadingMaxWidth = 720.dp

/** The words beside the text on a tablet. */
private val WordsPanelWidth = 380.dp
private val EndMascotSize = 72.dp
private val ProgressLine = 4.dp
private const val NOT_FOUND = 404
private const val END_KEY = "end"

@Composable
internal fun NewsArticleRoute(
    onBackClick: () -> Unit,
    onLibraryClick: () -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
    onDictationClick: (slug: String) -> Unit,
    viewModel: NewsArticleViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val speaker = rememberEnglishSpeaker()
    // The reading clock and the voice run only while the reader is on screen.
    LifecycleResumeEffect(viewModel, speaker) {
        viewModel.onReadingResumed()
        onPauseOrDispose {
            speaker?.stop()
            viewModel.onReadingPaused()
        }
    }
    val isReadingAll = speaker?.isReadingAll == true
    NewsArticleScreen(
        state = state,
        actions =
            NewsArticleActions(
                onBackClick = onBackClick,
                onLibraryClick = onLibraryClick,
                onSignInClick = onSignInClick,
                onSignUpClick = onSignUpClick,
                onRetry = viewModel::onRetry,
                onModeSelect = viewModel::onModeSelect,
                onLookChange = viewModel::onLookChange,
                onReachedEnd = viewModel::onReachedEnd,
                onRetryComplete = viewModel::onRetryComplete,
                onWordClick = viewModel::onWordClick,
                onLookupRetry = viewModel::onLookupRetry,
                onLookupDismiss = viewModel::onLookupDismiss,
                onSaveWord = viewModel::onSaveWord,
                onToggleKnown = viewModel::onToggleKnown,
                onSpeak = { speaker?.speak(it) },
                onListenClick = {
                    if (isReadingAll) {
                        speaker?.stop()
                    } else {
                        speaker?.readAll(state.article?.spokenText().orEmpty())
                    }
                },
                onDictationClick = { state.article?.let { onDictationClick(it.slug) } },
            ),
        voice = NewsVoiceState(speaker?.isReady == true, isReadingAll),
    )
    if (isReadingAll) KeepScreenOn()
}

private fun NewsArticle.spokenText(): List<String> =
    listOf(titleEn) + paragraphs.flatMap { it.sentences }.map { it.text }

/**
 * An article on its paper: the masthead, the text, and the tools (listen, language, words, style)
 * in a bar below, or under the word list that stands beside the text on a wide tablet.
 */
@Composable
internal fun NewsArticleScreen(
    state: NewsArticleUiState,
    actions: NewsArticleActions,
    voice: NewsVoiceState,
    modifier: Modifier = Modifier,
    windowWidth: WindowWidth = currentWindowWidth(),
) {
    var isAskingToSignIn by rememberSaveable { mutableStateOf(false) }
    if (isAskingToSignIn) {
        SaveWordSignInSheet(
            onSignUpClick = actions.onSignUpClick,
            onSignInClick = actions.onSignInClick,
            onDismiss = { isAskingToSignIn = false },
        )
    }
    val hasWordsPanel = windowWidth == WindowWidth.EXPANDED && state.article != null
    var sheet by rememberSaveable { mutableStateOf<ReaderSheet?>(null) }
    val listState = rememberLazyListState()
    val tools: @Composable (Modifier) -> Unit = { toolsModifier ->
        ReaderTools(
            mode = state.mode,
            voice = voice,
            hasWordsKey = !hasWordsPanel,
            onListenClick = actions.onListenClick,
            onModeClick = { actions.onModeSelect(state.mode.next()) },
            onWordsClick = { sheet = ReaderSheet.WORDS },
            onStyleClick = { sheet = ReaderSheet.STYLE },
            modifier = toolsModifier,
        )
    }
    val lookup: @Composable () -> Unit = {
        state.lookup?.let {
            WordLookupContent(
                state = it,
                canSpeak = voice.canSpeak,
                isSignedIn = state.isSignedIn,
                isKnown = it.vocabulary?.word in state.knownWords,
                actions =
                    WordLookupActions(
                        onSpeak = actions.onSpeak,
                        onRetry = actions.onLookupRetry,
                        onSave = actions.onSaveWord,
                        onToggleKnown = actions.onToggleKnown,
                        onGuestSave = { isAskingToSignIn = true },
                        onDismiss = actions.onLookupDismiss,
                    ),
            )
        }
    }
    NewsPaperTheme(look = state.look, modifier = modifier.fillMaxSize()) {
        Row {
            Column(modifier = Modifier.weight(1f)) {
                PaperTopBar(
                    onBackClick = actions.onBackClick,
                    onLibraryClick = actions.onLibraryClick,
                )
                state.staleError?.let { error ->
                    OfflineBanner(
                        error = error,
                        onRetry = actions.onRetry,
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                    )
                }
                // The tools below already stand clear of the navigation bar.
                val barsBelow =
                    if (hasWordsPanel) WindowInsets(0, 0, 0, 0) else WindowInsets.navigationBars
                Box(
                    modifier =
                        Modifier.weight(1f).fillMaxWidth().consumeWindowInsets(barsBelow),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ReaderContent(
                        state = state,
                        actions = actions,
                        listState = listState,
                    )
                    if (state.article != null) ScrollToTopButton(state = listState)
                }
                if (state.article != null) {
                    ReadingLine(listState)
                    if (!hasWordsPanel) {
                        tools(Modifier.fillMaxWidth().navigationBarsPadding())
                    }
                }
            }
            if (hasWordsPanel) {
                WordsPanel(
                    lookup = lookup,
                    words = {
                        WordList(
                            vocabulary = state.article?.vocabulary.orEmpty(),
                            knownWords = state.knownWords,
                            onWordClick = { actions.onWordClick(it, null) },
                        )
                    },
                    tools = { tools(Modifier.fillMaxWidth()) },
                    modifier = Modifier.width(WordsPanelWidth).fillMaxHeight(),
                )
            }
        }
        when (sheet) {
            ReaderSheet.STYLE ->
                ReaderStyleSheet(
                    look = state.look,
                    mode = state.mode,
                    onLookChange = actions.onLookChange,
                    onModeSelect = actions.onModeSelect,
                    onDismiss = { sheet = null },
                )
            ReaderSheet.WORDS ->
                WordListSheet(
                    vocabulary = state.article?.vocabulary.orEmpty(),
                    knownWords = state.knownWords,
                    onWordClick = {
                        sheet = null
                        actions.onWordClick(it, null)
                    },
                    onDismiss = { sheet = null },
                )
            null -> Unit
        }
        if (!hasWordsPanel && state.lookup != null) {
            PaperSheet(
                onDismiss = actions.onLookupDismiss,
                modifier = Modifier.testTag(TestTags.NEWS_WORD_SHEET),
            ) { lookup() }
        }
    }
}

private fun NewsReadingMode.next(): NewsReadingMode =
    NewsReadingMode.entries[(ordinal + 1) % NewsReadingMode.entries.size]

@Composable
private fun ReaderContent(
    state: NewsArticleUiState,
    actions: NewsArticleActions,
    listState: LazyListState,
) {
    val article = state.article
    val error = state.error
    when {
        article != null ->
            ArticleBody(
                article = article,
                state = state,
                actions = actions,
                listState = listState,
                modifier = Modifier.widthIn(max = ReadingMaxWidth).fillMaxSize(),
            )
        state.isLoading -> LoadingState(message = stringResource(R.string.news_loading_article))
        error != null -> ArticleError(error = error, actions = actions)
    }
}

/** How far down the article the reader is. */
@Composable
private fun ReadingLine(listState: LazyListState) {
    val paper = LocalReaderPaper.current
    val progress by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            val hidden = info.totalItemsCount - info.visibleItemsInfo.size
            when {
                !listState.canScrollForward -> 1f
                hidden <= 0 -> 0f
                else -> (listState.firstVisibleItemIndex.toFloat() / hidden).coerceIn(0f, 1f)
            }
        }
    }
    Box(
        modifier =
            Modifier.fillMaxWidth().height(ProgressLine).drawBehind {
                drawRect(paper.rule.copy(alpha = 0.25f))
                drawRect(
                    color = if (paper.isClassic) paper.ink else paper.mark,
                    size = Size(size.width * progress, size.height),
                )
            },
    )
}

/** Listen, language, words, style. The language key shows the current one and turns to the next. */
@Composable
private fun ReaderTools(
    mode: NewsReadingMode,
    voice: NewsVoiceState,
    hasWordsKey: Boolean,
    onListenClick: () -> Unit,
    onModeClick: () -> Unit,
    onWordsClick: () -> Unit,
    onStyleClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tools: @Composable (Modifier) -> Unit = { itemModifier ->
        if (voice.canSpeak) {
            ToolButton(
                text =
                    stringResource(
                        if (voice.isReadingAll) {
                            R.string.news_action_listen_stop
                        } else {
                            R.string.news_action_listen
                        },
                    ),
                iconRes = if (voice.isReadingAll) R.drawable.ic_pause else R.drawable.ic_volume,
                onClick = onListenClick,
                modifier = itemModifier,
            )
        }
        ToolButton(
            text = stringResource(mode.labelRes),
            iconRes = R.drawable.ic_languages,
            onClick = onModeClick,
            modifier = itemModifier,
        )
        if (hasWordsKey) {
            ToolButton(
                text = stringResource(R.string.news_action_words),
                iconRes = R.drawable.ic_notepad,
                onClick = onWordsClick,
                modifier = itemModifier,
            )
        }
        ToolButton(
            text = stringResource(R.string.news_title_style),
            iconRes = R.drawable.ic_type,
            onClick = onStyleClick,
            modifier = itemModifier,
        )
    }
    Row(
        modifier = modifier.padding(horizontal = Spacing.xs, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) { tools(Modifier.weight(1f)) }
}

@Composable
private fun ToolButton(
    text: String,
    iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val paper = LocalReaderPaper.current
    Column(
        modifier =
            modifier
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = Spacing.xs, vertical = Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = paper.ink,
            modifier = Modifier.size(Dimens.iconSm),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = paper.ink,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ArticleError(
    error: AppError,
    actions: NewsArticleActions,
) {
    val notFound = (error as? AppError.Server)?.status == NOT_FOUND
    ErrorState(
        error = error,
        onRetry = actions.onRetry,
        title = if (notFound) stringResource(R.string.news_title_not_found) else null,
    ) {
        if (notFound) {
            PaperButton(
                text = stringResource(R.string.news_action_back_to_list),
                onClick = actions.onBackClick,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ArticleBody(
    article: NewsArticle,
    state: NewsArticleUiState,
    actions: NewsArticleActions,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val onReachedEnd by rememberUpdatedState(actions.onReachedEnd)
    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.any { it.key == END_KEY } }
            .collect { visible -> if (visible) onReachedEnd() }
    }
    val markedWords =
        remember(article, state.knownWords) {
            article.vocabulary.filter { it.word !in state.knownWords }.map { it.word.lowercase() }
        }.toSet()
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding =
            PaddingValues(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        item(key = "head") { ArticleHead(article = article, fontSize = state.look.fontSize) }
        if (state.mode != NewsReadingMode.VIETNAMESE) {
            item(key = "hint") {
                Text(
                    text = stringResource(R.string.news_hint_tap_word),
                    style = AppTextStyles.Caption,
                    color = LocalReaderPaper.current.mark,
                )
            }
        }
        itemsIndexed(items = article.paragraphs, key = { _, it -> it.id }) { index, paragraph ->
            ParagraphBlock(
                paragraph = paragraph,
                mode = state.mode,
                fontSize = state.look.fontSize,
                markedWords = markedWords,
                isFirst = index == 0,
                onWordClick = actions.onWordClick,
            )
        }
        item(key = "credits") { Credits(article) }
        if (article.paragraphs.isNotEmpty()) {
            item(key = "dictation") {
                PaperButton(
                    text = stringResource(R.string.news_dictation_action_open),
                    onClick = actions.onDictationClick,
                    iconRes = R.drawable.ic_headphones,
                    isFilled = true,
                    modifier = Modifier.fillMaxWidth().testTag(TestTags.NEWS_DICTATION_OPEN),
                )
            }
        }
        item(key = END_KEY) { EndCard(state = state, onRetry = actions.onRetryComplete) }
        if (!state.isSignedIn) {
            item(key = "guest") { GuestCard(onSignInClick = actions.onSignInClick) }
        }
    }
}

/** Masthead line, headline and picture on newsprint; the picture first on the modern page. */
@Composable
private fun ArticleHead(
    article: NewsArticle,
    fontSize: Int,
) {
    val paper = LocalReaderPaper.current
    val level = article.stage?.let { stringResource(R.string.news_stage_label, it.score) }
    val minutes = stringResource(R.string.news_label_minutes, article.minutes)
    val topic = article.topic
    val picture: @Composable () -> Unit = { ArticlePicture(article) }
    val title: @Composable () -> Unit = {
        Text(
            text = article.titleEn,
            style = paper.paperHeadline(fontSize),
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = article.titleVi,
            style =
                paper.paperBody(fontSize).copy(
                    fontStyle = FontStyle.Italic,
                    color = paper.inkSoft,
                ),
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        if (paper.isClassic) {
            val date =
                article.publishedAt?.let {
                    paperDate(it.atZone(ZoneId.systemDefault()).toLocalDate())
                }
            MetaStrip(items = listOfNotNull(date, level, minutes))
            topic?.let {
                Text(
                    text = stringResource(it.nameRes).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = paper.kicker,
                )
            }
            title()
            picture()
        } else {
            picture()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                topic?.let { NewsTag(text = stringResource(it.nameRes), tone = it.tone) }
                Text(
                    text = listOfNotNull(level, minutes).joinToString(" · "),
                    style = MaterialTheme.typography.labelLarge,
                    color = paper.inkSoft,
                )
            }
            title()
        }
    }
}

@Composable
private fun ArticlePicture(article: NewsArticle) {
    val paper = LocalReaderPaper.current
    val shape = if (paper.isClassic) RectangleShape else MaterialTheme.shapes.medium
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        NewsCover(
            imageUrl = article.coverUrl,
            title = article.titleVi,
            seed = article.slug,
            modifier =
                Modifier.fillMaxWidth().border(
                    Dimens.borderHairline,
                    if (paper.isClassic) paper.ink else paper.rule,
                    shape,
                ),
            shape = shape,
            contentDescription =
                article.coverAlt ?: stringResource(R.string.news_cd_cover, article.titleVi),
            isPrinted = paper.isClassic,
        )
        article.coverCredit?.let {
            Text(
                text = stringResource(R.string.news_label_cover_credit, it),
                style = AppTextStyles.Caption,
                color = paper.inkSoft,
            )
        }
    }
}

/** A translation is set this much smaller than the English above it. */
private const val TRANSLATION_STEP = 2

/** English (tappable words), Vietnamese, or English followed by its translation. */
@Composable
private fun ParagraphBlock(
    paragraph: NewsParagraph,
    mode: NewsReadingMode,
    fontSize: Int,
    markedWords: Set<String>,
    isFirst: Boolean,
    onWordClick: (String, String?) -> Unit,
) {
    val paper = LocalReaderPaper.current
    val style = paper.paperBody(fontSize)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        if (mode != NewsReadingMode.VIETNAMESE) {
            ArticleParagraph(
                paragraph = paragraph,
                style = style,
                markedWords = markedWords,
                onWordClick = onWordClick,
                withDropCap = isFirst && paper.isClassic,
            )
        }
        if (mode != NewsReadingMode.ENGLISH) {
            Text(
                text = paragraph.translation,
                style =
                    if (mode == NewsReadingMode.BILINGUAL) {
                        paper.paperBody(fontSize - TRANSLATION_STEP).copy(
                            fontStyle = FontStyle.Italic,
                            color = paper.inkSoft,
                        )
                    } else {
                        style
                    },
            )
        }
    }
}

/** "Từ trong bài": the words the editors picked; a tap opens the word. */
@Composable
private fun WordListSheet(
    vocabulary: List<NewsVocabularyItem>,
    knownWords: Set<String>,
    onWordClick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    PaperSheet(onDismiss = onDismiss) {
        SheetTitle(title = stringResource(R.string.news_vocab_title), onDismiss = onDismiss)
        WordList(vocabulary, knownWords, onWordClick)
    }
}

/** What stands beside the article on a tablet: the word just tapped, the word list, the tools. */
@Composable
private fun WordsPanel(
    lookup: @Composable () -> Unit,
    words: @Composable () -> Unit,
    tools: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val paper = LocalReaderPaper.current
    Column(
        modifier =
            modifier
                .drawBehind {
                    drawRect(paper.rule, size = Size(Dimens.borderHairline.toPx(), size.height))
                }.systemBarsPadding()
                .padding(horizontal = Spacing.md),
    ) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            lookup()
            Text(
                text = stringResource(R.string.news_vocab_title),
                style = MaterialTheme.typography.titleLarge,
                color = paper.ink,
                modifier = Modifier.semantics { heading() },
            )
            words()
        }
        PaperRule()
        tools()
    }
}

@Composable
private fun WordList(
    vocabulary: List<NewsVocabularyItem>,
    knownWords: Set<String>,
    onWordClick: (String) -> Unit,
) {
    val paper = LocalReaderPaper.current
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        if (vocabulary.isEmpty()) {
            Text(
                text = stringResource(R.string.news_vocab_empty),
                style = AppTextStyles.ReadingBody,
                color = paper.inkSoft,
            )
        }
        vocabulary.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = paper.rule.copy(alpha = 0.3f))
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable { onWordClick(item.word) }
                        .padding(vertical = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text =
                            listOf(
                                item.word,
                                item.ipa,
                            ).filter { it.isNotBlank() }.joinToString("  "),
                        style = MaterialTheme.typography.titleSmall,
                        color = paper.ink,
                    )
                    Text(
                        text = item.meaning,
                        style = AppTextStyles.ReadingBody,
                        color = paper.inkSoft,
                    )
                }
                if (item.word in knownWords) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = stringResource(R.string.news_action_known),
                        tint = paper.mark,
                        modifier = Modifier.size(Dimens.iconSm),
                    )
                }
            }
        }
    }
}

@Composable
private fun Credits(article: NewsArticle) {
    val style = AppTextStyles.Caption
    val color = LocalReaderPaper.current.inkSoft
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.space2)) {
        if (article.sourceName.isNotBlank()) {
            Text(
                text = stringResource(R.string.news_label_source, article.sourceName),
                style = style,
                color = color,
            )
        }
        article.author?.let {
            Text(
                text = stringResource(R.string.news_label_author, it),
                style = style,
                color = color,
            )
        }
        if (article.attribution.isNotBlank()) {
            Text(
                text = article.attribution,
                style = style,
                color = color,
            )
        }
    }
}

/** The end of the article: reaching it marks the article read. */
@Composable
private fun EndCard(
    state: NewsArticleUiState,
    onRetry: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(modifier = Modifier.fillMaxWidth().testTag(TestTags.NEWS_ARTICLE_END)) {
        when {
            state.done ->
                ToeicCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.oy2_proud),
                            contentDescription = null,
                            modifier = Modifier.size(EndMascotSize),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            Text(
                                text = stringResource(R.string.news_end_title_done),
                                style = AppTextStyles.SectionTitle,
                                color = colors.onSurface,
                            )
                            Text(
                                text =
                                    stringResource(
                                        if (state.isSignedIn) {
                                            R.string.news_end_body_done
                                        } else {
                                            R.string.news_end_body_done_guest
                                        },
                                    ),
                                style = AppTextStyles.ReadingBody,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            state.completeFailed ->
                ToeicCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.news_end_failed),
                        style = AppTextStyles.ReadingBody,
                        color = colors.onSurface,
                    )
                    SecondaryButton(
                        text = stringResource(R.string.common_action_retry),
                        onClick = onRetry,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            else -> Box(modifier = Modifier.size(Dimens.iconMd))
        }
    }
}

@Composable
internal fun GuestCard(onSignInClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.news_guest_title),
            style = AppTextStyles.SectionTitle,
            color = colors.onSurface,
        )
        Text(
            text = stringResource(R.string.news_guest_body),
            style = AppTextStyles.ReadingBody,
            color = colors.onSurfaceVariant,
        )
        SecondaryButton(
            text = stringResource(R.string.news_action_sign_in),
            onClick = onSignInClick,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_log_in),
                    contentDescription = null,
                )
            },
        )
    }
}

private val ReadingState =
    NewsArticleUiState(
        article = PreviewNewsArticle,
        isLoading = false,
        isSignedIn = true,
        mode = NewsReadingMode.BILINGUAL,
    )

@Preview(name = "Classic", widthDp = 390, heightDp = 844)
@Preview(name = "Classic, 320dp, 200%", widthDp = 320, heightDp = 640, fontScale = 2f)
@Preview(name = "Classic, tablet", widthDp = 1000, heightDp = 760)
@Composable
private fun NewsArticleClassicPreview() {
    NewsArticleScreen(ReadingState, NewsArticleActions(), NewsVoiceState(canSpeak = true))
}

@Preview(name = "Classic, dark", widthDp = 390, heightDp = 844)
@Composable
private fun NewsArticleClassicDarkPreview() {
    NewsArticleScreen(
        ReadingState.copy(look = ReaderLook(isDark = true), mode = NewsReadingMode.ENGLISH),
        NewsArticleActions(),
        NewsVoiceState(canSpeak = true, isReadingAll = true),
    )
}

@Preview(name = "Modern", widthDp = 390, heightDp = 844)
@Composable
private fun NewsArticleModernPreview() {
    NewsArticleScreen(
        ReadingState.copy(look = ReaderLook(style = ReaderStyle.MODERN)),
        NewsArticleActions(),
        NewsVoiceState(canSpeak = true),
    )
}

@Preview(name = "Modern, dark, guest, done", widthDp = 390, heightDp = 844)
@Composable
private fun NewsArticleModernDarkPreview() {
    NewsArticleScreen(
        ReadingState.copy(
            look = ReaderLook(style = ReaderStyle.MODERN, isDark = true),
            mode = NewsReadingMode.VIETNAMESE,
            isSignedIn = false,
            done = true,
        ),
        NewsArticleActions(),
        NewsVoiceState(),
    )
}

@Preview(name = "Loading", widthDp = 360, heightDp = 640)
@Composable
private fun NewsArticleLoadingPreview() {
    NewsArticleScreen(NewsArticleUiState(), NewsArticleActions(), NewsVoiceState())
}

@Preview(name = "Offline", widthDp = 360, heightDp = 640)
@Composable
private fun NewsArticleErrorPreview() {
    NewsArticleScreen(
        NewsArticleUiState(isLoading = false, error = AppError.Network),
        NewsArticleActions(),
        NewsVoiceState(),
    )
}

@Preview(name = "Word sheet", widthDp = 360)
@Composable
private fun NewsArticleLookupPreview() {
    NewsPaperTheme(look = ReaderLook()) {
        WordLookupContent(
            state =
                WordLookupUiState(
                    word = "productivity",
                    context = null,
                    isLoading = false,
                    result = PreviewWordLookup,
                    vocabulary = PreviewNewsArticle.vocabulary.firstOrNull(),
                ),
            canSpeak = true,
            isSignedIn = true,
            isKnown = false,
            actions = WordLookupActions(),
            modifier = Modifier.padding(Spacing.md),
        )
    }
}

@Preview(name = "Tablet", widthDp = 1280, heightDp = 800)
@Composable
private fun NewsArticleTabletPreview() {
    NewsArticleScreen(
        NewsArticleUiState(
            isLoading = false,
            article = PreviewNewsArticle,
            lookup =
                WordLookupUiState(
                    word = "productivity",
                    context = null,
                    isLoading = false,
                    result = PreviewWordLookup,
                    vocabulary = null,
                ),
        ),
        NewsArticleActions(),
        NewsVoiceState(canSpeak = true),
        windowWidth = WindowWidth.EXPANDED,
    )
}

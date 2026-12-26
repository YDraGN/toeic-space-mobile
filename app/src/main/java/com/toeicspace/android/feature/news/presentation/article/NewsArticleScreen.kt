package com.toeicspace.android.feature.news.presentation.article

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.AppTopBar
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.SoftPageGradientBrush
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.news.domain.NewsArticle
import com.toeicspace.android.feature.news.domain.NewsParagraph
import com.toeicspace.android.feature.news.domain.NewsReadingMode
import com.toeicspace.android.feature.news.domain.NewsVocabularyItem
import com.toeicspace.android.feature.news.presentation.components.NewsCover
import com.toeicspace.android.feature.news.presentation.components.NewsTag
import com.toeicspace.android.feature.news.presentation.components.PreviewNewsArticle
import com.toeicspace.android.feature.news.presentation.components.PreviewWordLookup
import com.toeicspace.android.feature.news.presentation.components.nameRes
import com.toeicspace.android.feature.news.presentation.components.tone

/** Everything the reader can ask its host to do. */
data class NewsArticleActions(
    val onBackClick: () -> Unit = {},
    val onSignInClick: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onModeSelect: (NewsReadingMode) -> Unit = {},
    val onReachedEnd: () -> Unit = {},
    val onRetryComplete: () -> Unit = {},
    val onWordClick: (word: String, context: String?) -> Unit = { _, _ -> },
    val onLookupRetry: () -> Unit = {},
    val onLookupDismiss: () -> Unit = {},
    val onSpeak: (String) -> Unit = {},
    val onDictationClick: () -> Unit = {},
)

/** A comfortable line length for reading on tablets. */
private val ReadingMaxWidth = 720.dp
private val EndMascotSize = 72.dp
private const val NOT_FOUND = 404
private const val END_KEY = "end"

/** English words a learner can look up (letters, inner apostrophes and hyphens). */
private val WordPattern = Regex("[A-Za-z][A-Za-z'’-]*[A-Za-z]|[A-Za-z]")

@Composable
internal fun NewsArticleRoute(
    onBackClick: () -> Unit,
    onSignInClick: () -> Unit,
    onDictationClick: (slug: String) -> Unit,
    viewModel: NewsArticleViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val speaker = rememberEnglishSpeaker()
    // The reading clock runs only while the reader is on screen.
    LifecycleResumeEffect(viewModel) {
        viewModel.onReadingResumed()
        onPauseOrDispose { viewModel.onReadingPaused() }
    }
    NewsArticleScreen(
        state = state,
        actions =
            NewsArticleActions(
                onBackClick = onBackClick,
                onSignInClick = onSignInClick,
                onRetry = viewModel::onRetry,
                onModeSelect = viewModel::onModeSelect,
                onReachedEnd = viewModel::onReachedEnd,
                onRetryComplete = viewModel::onRetryComplete,
                onWordClick = viewModel::onWordClick,
                onLookupRetry = viewModel::onLookupRetry,
                onLookupDismiss = viewModel::onLookupDismiss,
                onSpeak = { speaker?.speak(it) },
                onDictationClick = { state.article?.let { onDictationClick(it.slug) } },
            ),
        windowWidth = currentWindowWidth(),
        canSpeak = speaker?.isReady == true,
    )
}

@Composable
internal fun NewsArticleScreen(
    state: NewsArticleUiState,
    actions: NewsArticleActions,
    windowWidth: WindowWidth,
    canSpeak: Boolean,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.background(SoftPageGradientBrush),
        containerColor = Color.Transparent,
        topBar = {
            Column {
                AppTopBar(
                    leadingContent = {
                        ToeicIconButton(
                            onClick = actions.onBackClick,
                            contentDescription = stringResource(R.string.common_action_back),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_chevron_left),
                                contentDescription = null,
                            )
                        }
                        Text(
                            text =
                                state.article?.titleVi ?: stringResource(R.string.news_title_list),
                            style = AppTextStyles.CourseTitle,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(start = Spacing.smd),
                        )
                    },
                )
                if (state.article != null) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        ModeSwitch(
                            mode = state.mode,
                            onSelect = actions.onModeSelect,
                            modifier =
                                Modifier
                                    .widthIn(max = ReadingMaxWidth)
                                    .fillMaxWidth()
                                    .padding(horizontal = Spacing.md, vertical = Spacing.xs),
                        )
                    }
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
            contentAlignment = Alignment.TopCenter,
        ) {
            val article = state.article
            val error = state.error
            when {
                article != null ->
                    ArticleBody(
                        article = article,
                        state = state,
                        actions = actions,
                        wide = windowWidth.isAtLeastMedium,
                        modifier = Modifier.widthIn(max = ReadingMaxWidth).fillMaxSize(),
                    )
                state.isLoading ->
                    LoadingState(
                        message = stringResource(R.string.news_loading_article),
                    )
                error != null -> ArticleError(error = error, actions = actions)
            }
        }
    }

    val lookup = state.lookup
    if (lookup != null) {
        WordLookupSheet(
            state = lookup,
            canSpeak = canSpeak,
            onSpeak = actions.onSpeak,
            onRetry = actions.onLookupRetry,
            onDismiss = actions.onLookupDismiss,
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
            SecondaryButton(
                text = stringResource(R.string.news_action_back_to_list),
                onClick = actions.onBackClick,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** English / Song ngữ / Tiếng Việt. */
@Composable
private fun ModeSwitch(
    mode: NewsReadingMode,
    onSelect: (NewsReadingMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.news_cd_mode)
    val colors = MaterialTheme.colorScheme
    val modes = NewsReadingMode.entries
    SingleChoiceSegmentedButtonRow(
        modifier =
            modifier
                .testTag(TestTags.NEWS_MODE_SWITCH)
                .semantics { contentDescription = description },
    ) {
        modes.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == mode,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                colors =
                    SegmentedButtonDefaults.colors(
                        activeContainerColor = colors.primary,
                        activeContentColor = colors.onPrimary,
                        inactiveContainerColor = colors.surface,
                        inactiveContentColor = colors.onSurface,
                    ),
                icon = {},
                label = {
                    Text(
                        text = stringResource(option.labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                },
            )
        }
    }
}

private val NewsReadingMode.labelRes: Int
    get() =
        when (this) {
            NewsReadingMode.ENGLISH -> R.string.news_mode_english
            NewsReadingMode.BILINGUAL -> R.string.news_mode_bilingual
            NewsReadingMode.VIETNAMESE -> R.string.news_mode_vietnamese
        }

@Composable
private fun ArticleBody(
    article: NewsArticle,
    state: NewsArticleUiState,
    actions: NewsArticleActions,
    wide: Boolean,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val onReachedEnd by rememberUpdatedState(actions.onReachedEnd)
    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.any { it.key == END_KEY } }
            .collect { visible -> if (visible) onReachedEnd() }
    }
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding =
            PaddingValues(
                horizontal = if (wide) Spacing.lg else Spacing.md,
                vertical = Spacing.smd,
            ),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        item(key = "head") {
            ArticleHead(
                article = article,
                showHint =
                    state.mode != NewsReadingMode.VIETNAMESE,
                onDictationClick = actions.onDictationClick,
            )
        }
        items(items = article.paragraphs, key = { it.id }) { paragraph ->
            ParagraphBlock(
                paragraph = paragraph,
                mode = state.mode,
                onWordClick = actions.onWordClick,
            )
        }
        if (article.vocabulary.isNotEmpty()) {
            item(key = "vocabulary") {
                VocabularyCard(vocabulary = article.vocabulary, onWordClick = actions.onWordClick)
            }
        }
        item(key = "credits") { Credits(article) }
        item(key = END_KEY) {
            EndCard(state = state, onRetry = actions.onRetryComplete)
        }
        if (!state.isSignedIn) {
            item(key = "guest") { GuestCard(onSignInClick = actions.onSignInClick) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArticleHead(
    article: NewsArticle,
    showHint: Boolean,
    onDictationClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        NewsCover(
            imageUrl = article.coverUrl,
            title = article.titleVi,
            seed = article.slug,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            contentDescription =
                article.coverAlt ?: stringResource(R.string.news_cd_cover, article.titleVi),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            article.stage?.let {
                NewsTag(
                    text =
                        stringResource(
                            R.string.news_stage_full,
                            it.score,
                            stringResource(it.nameRes),
                        ),
                    tone = it.tone,
                )
            }
            article.topic?.let { NewsTag(text = stringResource(it.nameRes), tone = it.tone) }
            NewsTag(
                text = stringResource(R.string.news_label_minutes, article.minutes),
                tone = SkyTone,
                iconRes = R.drawable.ic_clock,
            )
        }
        Text(text = article.titleEn, style = AppTextStyles.Editorial, color = colors.onSurface)
        Text(
            text = article.titleVi,
            style = AppTextStyles.CourseTitle,
            color = colors.onSurfaceVariant,
        )
        article.summaryVi?.let {
            Text(text = it, style = AppTextStyles.ReadingBody, color = colors.onSurfaceVariant)
        }
        if (article.paragraphs.isNotEmpty()) {
            SecondaryButton(
                text = stringResource(R.string.news_dictation_action_open),
                onClick = onDictationClick,
                modifier = Modifier.fillMaxWidth().testTag(TestTags.NEWS_DICTATION_OPEN),
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_headphones),
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSm),
                    )
                },
            )
        }
        if (showHint) {
            Text(
                text = stringResource(R.string.news_hint_tap_word),
                style = AppTextStyles.Caption,
                color = colors.primary,
            )
        }
    }
}

/** English (tappable words), Vietnamese, or English followed by its translation. */
@Composable
private fun ParagraphBlock(
    paragraph: NewsParagraph,
    mode: NewsReadingMode,
    onWordClick: (String, String?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        if (mode != NewsReadingMode.VIETNAMESE) {
            val linkStyles =
                TextLinkStyles(
                    style = SpanStyle(),
                    pressedStyle = SpanStyle(background = colors.primaryContainer),
                )
            val onWord by rememberUpdatedState(onWordClick)
            val text =
                remember(
                    paragraph,
                    linkStyles,
                ) { paragraph.tappableText(linkStyles) { w, s -> onWord(w, s) } }
            Text(text = text, style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
        }
        when (mode) {
            NewsReadingMode.BILINGUAL ->
                Text(
                    text = paragraph.translation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .background(QuietFill)
                            .padding(horizontal = Spacing.smd, vertical = Spacing.sm),
                )
            NewsReadingMode.VIETNAMESE ->
                Text(
                    text = paragraph.translation,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurface,
                )
            NewsReadingMode.ENGLISH -> Unit
        }
    }
}

/** Every English word is a link; tapping it looks the word up with its sentence as context. */
private fun NewsParagraph.tappableText(
    styles: TextLinkStyles,
    onWordClick: (word: String, sentence: String) -> Unit,
): AnnotatedString =
    buildAnnotatedString {
        sentences.forEachIndexed { index, sentence ->
            if (index > 0) append(' ')
            var cursor = 0
            WordPattern.findAll(sentence.text).forEach { match ->
                append(sentence.text.substring(cursor, match.range.first))
                val word = match.value
                withLink(
                    LinkAnnotation.Clickable(
                        tag = word,
                        styles = styles,
                    ) { onWordClick(word, sentence.text) },
                ) { append(word) }
                cursor = match.range.last + 1
            }
            append(sentence.text.substring(cursor))
        }
    }

@Composable
private fun VocabularyCard(
    vocabulary: List<NewsVocabularyItem>,
    onWordClick: (String, String?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    ToeicCard(modifier = Modifier.fillMaxWidth(), itemSpacing = Spacing.sm) {
        Text(
            text = stringResource(R.string.news_vocab_title),
            style = AppTextStyles.SectionTitle,
            color = colors.onSurface,
        )
        vocabulary.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = colors.outlineVariant)
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraSmall)
                        .clickable { onWordClick(item.word, null) }
                        .padding(vertical = Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.space2),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.word,
                        style = AppTextStyles.ListItemTitle,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                    )
                    if (item.ipa.isNotBlank()) {
                        Text(
                            text = item.ipa,
                            style = AppTextStyles.Caption,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = item.meaning,
                    style = AppTextStyles.ReadingBody,
                    color = colors.onSurface,
                )
            }
        }
    }
}

@Composable
private fun Credits(article: NewsArticle) {
    val style = AppTextStyles.Caption
    val color = MaterialTheme.colorScheme.onSurfaceVariant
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
        article.coverCredit?.let {
            Text(
                text = stringResource(R.string.news_label_cover_credit, it),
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

@Preview(name = "Bilingual - Phone", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun NewsArticleBilingualPhonePreview() {
    ToeicSpaceTheme {
        NewsArticleScreen(ReadingState, NewsArticleActions(), WindowWidth.COMPACT, canSpeak = true)
    }
}

@Preview(name = "English - Tablet", showBackground = true, widthDp = 1000, heightDp = 760)
@Composable
private fun NewsArticleEnglishTabletPreview() {
    ToeicSpaceTheme {
        NewsArticleScreen(
            ReadingState.copy(mode = NewsReadingMode.ENGLISH),
            NewsArticleActions(),
            WindowWidth.EXPANDED,
            canSpeak = true,
        )
    }
}

@Preview(
    name = "Vietnamese, guest, done - Phone",
    showBackground = true,
    widthDp = 360,
    heightDp = 800,
)
@Composable
private fun NewsArticleVietnamesePreview() {
    ToeicSpaceTheme {
        NewsArticleScreen(
            ReadingState.copy(mode = NewsReadingMode.VIETNAMESE, isSignedIn = false, done = true),
            NewsArticleActions(),
            WindowWidth.COMPACT,
            canSpeak = false,
        )
    }
}

@Preview(name = "Loading - Phone", showBackground = true, widthDp = 360, heightDp = 640)
@Preview(name = "Loading - Tablet", showBackground = true, widthDp = 840, heightDp = 600)
@Composable
private fun NewsArticleLoadingPreview() {
    ToeicSpaceTheme {
        NewsArticleScreen(
            NewsArticleUiState(),
            NewsArticleActions(),
            WindowWidth.COMPACT,
            canSpeak = false,
        )
    }
}

@Preview(name = "Offline - Phone", showBackground = true, widthDp = 360, heightDp = 640)
@Preview(name = "Offline - Tablet", showBackground = true, widthDp = 840, heightDp = 600)
@Composable
private fun NewsArticleErrorPreview() {
    ToeicSpaceTheme {
        NewsArticleScreen(
            NewsArticleUiState(isLoading = false, error = AppError.Network),
            NewsArticleActions(),
            WindowWidth.COMPACT,
            canSpeak = false,
        )
    }
}

@Preview(name = "Not found - Phone", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun NewsArticleNotFoundPreview() {
    ToeicSpaceTheme {
        NewsArticleScreen(
            NewsArticleUiState(
                isLoading = false,
                error = AppError.Server(code = "NEWS_ARTICLE_NOT_FOUND", status = 404),
            ),
            NewsArticleActions(),
            WindowWidth.COMPACT,
            canSpeak = false,
        )
    }
}

@Preview(name = "Word sheet content - Phone", showBackground = true, widthDp = 360)
@Composable
private fun NewsArticleLookupPreview() {
    ToeicSpaceTheme {
        WordLookupContent(
            state =
                WordLookupUiState(
                    word = "productivity",
                    context = null,
                    isLoading = false,
                    result = PreviewWordLookup,
                ),
            canSpeak = true,
            onSpeak = {},
            onRetry = {},
            modifier = Modifier.padding(Spacing.lg),
        )
    }
}

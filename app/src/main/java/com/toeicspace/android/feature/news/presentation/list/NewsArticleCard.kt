package com.toeicspace.android.feature.news.presentation.list

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalReaderPaper
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.news.domain.NewsArticleSummary
import com.toeicspace.android.feature.news.domain.ReaderLook
import com.toeicspace.android.feature.news.presentation.components.NewsCover
import com.toeicspace.android.feature.news.presentation.components.NewsPaperTheme
import com.toeicspace.android.feature.news.presentation.components.PaperRule
import com.toeicspace.android.feature.news.presentation.components.PreviewNewsSummaries
import com.toeicspace.android.feature.news.presentation.components.nameRes
import com.toeicspace.android.feature.news.presentation.components.paperHeadline

private const val LEAD_SIZE = 16
private const val ROW_SIZE = 10
private val ThumbnailSize = 96.dp

/** The first story of the front page: a wide picture and a large headline. */
@Composable
internal fun NewsLeadStory(
    article: NewsArticleSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val paper = LocalReaderPaper.current
    Column(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        StoryPicture(article = article, modifier = Modifier.fillMaxWidth())
        Text(text = article.titleEn, style = paper.paperHeadline(LEAD_SIZE))
        Text(
            text = article.titleVi,
            style = AppTextStyles.Translation,
            color = paper.inkSoft,
        )
        StoryMeta(article)
    }
}

/** One story: headline, its Vietnamese title and a small picture at the end. */
@Composable
internal fun NewsArticleRow(
    article: NewsArticleSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val paper = LocalReaderPaper.current
    Column(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        PaperRule()
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.smd)) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(text = article.titleEn, style = paper.paperHeadline(ROW_SIZE))
                Text(
                    text = article.titleVi,
                    style = AppTextStyles.TranslationSmall,
                    color = paper.inkSoft,
                )
                StoryMeta(article)
            }
            StoryPicture(
                article = article,
                ratio = 1f,
                modifier = Modifier.width(ThumbnailSize),
            )
        }
    }
}

@Composable
private fun StoryPicture(
    article: NewsArticleSummary,
    modifier: Modifier = Modifier,
    ratio: Float = 16f / 9f,
) {
    val paper = LocalReaderPaper.current
    val shape = if (paper.isClassic) RectangleShape else MaterialTheme.shapes.small
    NewsCover(
        imageUrl = article.coverUrl,
        title = article.titleVi,
        seed = article.slug,
        modifier = modifier.border(Dimens.borderHairline, paper.rule, shape),
        shape = shape,
        contentDescription =
            article.coverAlt ?: stringResource(R.string.news_cd_cover, article.titleVi),
        ratio = ratio,
        isPrinted = paper.isClassic,
    )
}

/** "Du lịch · TOEIC 650+ · 4 phút đọc", then where the learner is with it. */
@Composable
private fun StoryMeta(article: NewsArticleSummary) {
    val paper = LocalReaderPaper.current
    val facts =
        listOfNotNull(
            article.topic?.let { stringResource(it.nameRes) },
            article.stage?.let { stringResource(R.string.news_stage_label, it.score) },
            stringResource(R.string.news_label_minutes, article.minutes),
            stringResource(R.string.news_label_featured).takeIf { article.featured },
            stringResource(R.string.news_label_reading).takeIf { article.inProgress },
        )
    Text(
        text = facts.joinToString(" · "),
        style = MaterialTheme.typography.labelLarge,
        color = paper.inkSoft,
    )
    if (article.done) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = paper.kicker,
                modifier = Modifier.size(Spacing.md),
            )
            Text(
                text = stringResource(R.string.news_label_done),
                style = MaterialTheme.typography.labelLarge,
                color = paper.kicker,
            )
        }
    }
}

@Preview(widthDp = 360)
@Preview(widthDp = 320, fontScale = 2f)
@Composable
private fun NewsStoriesPreview() {
    NewsPaperTheme(look = ReaderLook()) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            NewsLeadStory(article = PreviewNewsSummaries[0], onClick = {})
            NewsArticleRow(article = PreviewNewsSummaries[1], onClick = {})
        }
    }
}

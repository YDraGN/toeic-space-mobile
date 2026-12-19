package com.toeicspace.android.feature.news.presentation.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.news.domain.NewsArticleSummary
import com.toeicspace.android.feature.news.presentation.components.NewsCover
import com.toeicspace.android.feature.news.presentation.components.NewsTag
import com.toeicspace.android.feature.news.presentation.components.PreviewNewsSummaries
import com.toeicspace.android.feature.news.presentation.components.nameRes
import com.toeicspace.android.feature.news.presentation.components.tone

/** Cover, Vietnamese title, English title and one row of tags (stage, topic, reading time, progress). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NewsArticleCard(
    article: NewsArticleSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ToeicCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(Spacing.smd),
        itemSpacing = Spacing.sm,
        onClick = onClick,
    ) {
        Box {
            NewsCover(
                imageUrl = article.coverUrl,
                title = article.titleVi,
                seed = article.slug,
                modifier = Modifier.fillMaxWidth(),
                contentDescription =
                    article.coverAlt ?: stringResource(R.string.news_cd_cover, article.titleVi),
            )
            if (article.featured) {
                NewsTag(
                    text = stringResource(R.string.news_label_featured),
                    tone = BlushTone,
                    modifier = Modifier.align(Alignment.TopStart).padding(Spacing.sm),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = article.titleVi,
                style = AppTextStyles.CourseTitle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = article.titleEn,
                style = AppTextStyles.Caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            article.stage?.let { stage ->
                NewsTag(
                    text = stringResource(R.string.news_stage_label, stage.score),
                    tone = stage.tone,
                )
            }
            article.topic?.let { topic ->
                NewsTag(text = stringResource(topic.nameRes), tone = topic.tone)
            }
            NewsTag(
                text = stringResource(R.string.news_label_minutes, article.minutes),
                tone = SkyTone,
                iconRes = R.drawable.ic_clock,
            )
            when {
                article.done ->
                    NewsTag(
                        text = stringResource(R.string.news_label_done),
                        tone = MintTone,
                        iconRes = R.drawable.ic_check,
                    )
                article.inProgress ->
                    NewsTag(text = stringResource(R.string.news_label_reading), tone = PeachTone)
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFE7FAFF, widthDp = 360)
@Composable
private fun NewsArticleCardPreview() {
    ToeicSpaceTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            NewsArticleCard(article = PreviewNewsSummaries[0], onClick = {})
            NewsArticleCard(article = PreviewNewsSummaries[1], onClick = {})
        }
    }
}

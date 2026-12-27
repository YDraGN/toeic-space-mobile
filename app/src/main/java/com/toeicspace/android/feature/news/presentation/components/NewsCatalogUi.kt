package com.toeicspace.android.feature.news.presentation.components

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.CourseCoverBrushes
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.news.domain.NewsStage
import com.toeicspace.android.feature.news.domain.NewsTopic
import com.toeicspace.android.feature.news.domain.WordPartOfSpeech

/** Stage names of the web catalog ("TOEIC 650+ · Tăng tốc"). */
@get:StringRes
internal val NewsStage.nameRes: Int
    get() =
        when (this) {
            NewsStage.C1 -> R.string.news_stage_c1
            NewsStage.C2 -> R.string.news_stage_c2
            NewsStage.C3 -> R.string.news_stage_c3
            NewsStage.C4 -> R.string.news_stage_c4
            NewsStage.C5 -> R.string.news_stage_c5
        }

/** Stages climb from calm mint to warm blush, like the course level meter. */
internal val NewsStage.tone: TagTone
    @Composable @ReadOnlyComposable
    get() =
        when (this) {
            NewsStage.C1 -> MintTone
            NewsStage.C2 -> SkyTone
            NewsStage.C3 -> LilacTone
            NewsStage.C4 -> PeachTone
            NewsStage.C5 -> BlushTone
        }

@get:StringRes
internal val NewsTopic.nameRes: Int
    get() =
        when (this) {
            NewsTopic.BUSINESS -> R.string.news_topic_business
            NewsTopic.TECHNOLOGY -> R.string.news_topic_technology
            NewsTopic.LIFESTYLE -> R.string.news_topic_lifestyle
            NewsTopic.TRAVEL -> R.string.news_topic_travel
            NewsTopic.ENVIRONMENT -> R.string.news_topic_environment
            NewsTopic.EDUCATION -> R.string.news_topic_education
        }

/** Each topic keeps its own hue, so a long list is not one blue. */
internal val NewsTopic.tone: TagTone
    @Composable @ReadOnlyComposable
    get() =
        when (this) {
            NewsTopic.BUSINESS -> SkyTone
            NewsTopic.TECHNOLOGY -> LilacTone
            NewsTopic.LIFESTYLE -> BlushTone
            NewsTopic.TRAVEL -> PeachTone
            NewsTopic.ENVIRONMENT -> MintTone
            NewsTopic.EDUCATION -> SkyTone
        }

@get:StringRes
internal val WordPartOfSpeech.labelRes: Int
    get() =
        when (this) {
            WordPartOfSpeech.NOUN -> R.string.news_pos_noun
            WordPartOfSpeech.VERB -> R.string.news_pos_verb
            WordPartOfSpeech.ADJECTIVE -> R.string.news_pos_adjective
            WordPartOfSpeech.ADVERB -> R.string.news_pos_adverb
            WordPartOfSpeech.PREPOSITION -> R.string.news_pos_preposition
            WordPartOfSpeech.CONJUNCTION -> R.string.news_pos_conjunction
            WordPartOfSpeech.PRONOUN -> R.string.news_pos_pronoun
            WordPartOfSpeech.DETERMINER -> R.string.news_pos_determiner
            WordPartOfSpeech.INTERJECTION -> R.string.news_pos_interjection
            WordPartOfSpeech.PHRASE -> R.string.news_pos_phrase
            WordPartOfSpeech.OTHER -> R.string.news_pos_other
        }

/** Small tinted pill (fill and text of one [tone]), optionally with a leading icon. */
@Composable
internal fun NewsTag(
    text: String,
    tone: TagTone,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
) {
    Row(
        modifier =
            modifier
                .clip(PillShape)
                .background(tone.container)
                .padding(horizontal = Spacing.sm, vertical = Spacing.space2),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = tone.content,
                modifier = Modifier.size(TagIconSize),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = tone.content,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val TagIconSize = 12.dp

/** Cover picked from the slug when an article has no image, so neighbours differ. */
internal fun newsCoverIndex(seed: String): Int =
    Math.floorMod(seed.hashCode(), CourseCoverBrushes.size)

/**
 * 16:9 article cover. A gradient with a pearl sits underneath, so an article without a cover (or
 * one that fails to load) still has one and nothing jumps while the image loads. [isPrinted] takes
 * the colour out, for the classic paper.
 */
@Composable
internal fun NewsCover(
    imageUrl: String?,
    title: String,
    seed: String,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.small,
    contentDescription: String? = stringResource(R.string.news_cd_cover, title),
    ratio: Float = COVER_RATIO,
    isPrinted: Boolean = false,
) {
    val filter = if (isPrinted) PrintedFilter else null
    Box(
        modifier =
            modifier
                .aspectRatio(ratio)
                .clip(shape)
                .background(
                    if (isPrinted) PrintedBrush else CourseCoverBrushes[newsCoverIndex(seed)],
                ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_glowing_pearl),
            contentDescription = null,
            colorFilter = filter,
            modifier = Modifier.fillMaxSize(PEARL_FRACTION),
        )
        if (imageUrl != null) {
            AsyncImage(
                model = imageUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                colorFilter = filter,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Newsprint has no colour. */
private val PrintedFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
private val PrintedBrush = SolidColor(Color.Gray)

private const val COVER_RATIO = 16f / 9f
private const val PEARL_FRACTION = 0.4f

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun NewsTagsPreview() {
    ToeicSpaceTheme {
        Row(
            modifier = Modifier.padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            NewsStage.entries.forEach {
                NewsTag(text = stringResource(R.string.news_stage_label, it.score), tone = it.tone)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun NewsCoverPreview() {
    ToeicSpaceTheme {
        NewsCover(
            imageUrl = null,
            title = "Students learn online",
            seed = "voa-1",
            modifier = Modifier.fillMaxWidth().padding(Spacing.md),
        )
    }
}

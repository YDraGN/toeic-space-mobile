package com.toeicspace.android.feature.practice.presentation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.CoralBadge
import com.toeicspace.android.core.ui.theme.DeepSeaFill
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.NightSea
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TaglineCream
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.core.ui.theme.hardShadow
import com.toeicspace.android.feature.dictation.presentation.components.PixelShape

/** One learning game on the "Luyện tập" tab. Add a card by adding an entry to the hub's list. */
data class PracticeGame(
    val key: String,
    @param:StringRes val titleRes: Int,
    @param:StringRes val taglineRes: Int,
    @param:StringRes val bodyRes: Int,
    @param:DrawableRes val mascotRes: Int,
    @param:DrawableRes val iconRes: Int,
    val onClick: () -> Unit,
)

private val GameMascotSize = 84.dp
private val WashiWidth = 84.dp
private val WashiHeight = 20.dp
private const val WASHI_TILT_DEGREES = -5f

/**
 * The "Luyện tập" tab: a small hub of learning games, open to guests too (the games save
 * progress only for signed-in learners, like the web).
 */
@Composable
internal fun PracticeHub(
    games: List<PracticeGame>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.md)
                .padding(top = Spacing.sm, bottom = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = stringResource(R.string.practice_title_hub),
                style = AppTextStyles.Editorial,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.practice_body_hub),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        games.forEach { game -> PracticeGameCard(game) }
    }
}

/** The games available on this build. */
internal fun practiceGames(
    onDictationClick: () -> Unit,
    onExamClick: () -> Unit = {},
    onGrammarClick: () -> Unit = {},
    onNewsClick: () -> Unit = {},
    onVideoClick: () -> Unit = {},
): List<PracticeGame> =
    listOf(
        PracticeGame(
            key = "dictation",
            titleRes = R.string.dictation_title,
            taglineRes = R.string.dictation_tagline,
            bodyRes = R.string.dictation_body_hub,
            mascotRes = R.drawable.oy2_listening,
            iconRes = R.drawable.ic_headphones,
            onClick = onDictationClick,
        ),
        PracticeGame(
            key = "exam",
            titleRes = R.string.exam_title_home,
            taglineRes = R.string.exam_tagline,
            bodyRes = R.string.exam_body_hub,
            mascotRes = R.drawable.oy2_determined,
            iconRes = R.drawable.ic_file_text,
            onClick = onExamClick,
        ),
        PracticeGame(
            key = "grammar",
            titleRes = R.string.practice_title_grammar,
            taglineRes = R.string.practice_tagline_grammar,
            bodyRes = R.string.practice_body_grammar,
            mascotRes = R.drawable.oy2_reading,
            iconRes = R.drawable.ic_book_open,
            onClick = onGrammarClick,
        ),
        PracticeGame(
            key = "news",
            titleRes = R.string.practice_news_title,
            taglineRes = R.string.practice_news_tagline,
            bodyRes = R.string.practice_news_body,
            mascotRes = R.drawable.oy2_search,
            iconRes = R.drawable.ic_newspaper,
            onClick = onNewsClick,
        ),
        PracticeGame(
            key = "video",
            titleRes = R.string.video_hub_title,
            taglineRes = R.string.video_hub_tagline,
            bodyRes = R.string.video_hub_body,
            mascotRes = R.drawable.oy2_cheer,
            iconRes = R.drawable.ic_video,
            onClick = onVideoClick,
        ),
    )

@Composable
private fun PracticeGameCard(game: PracticeGame) {
    val shape = MaterialTheme.shapes.medium
    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            onClick = game.onClick,
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.sm).hardShadow(shape),
            shape = shape,
            color = CardSurface,
            border = BorderStroke(Dimens.strokeThin, CardBorder),
        ) {
            Row(
                modifier =
                    Modifier.padding(
                        start = Spacing.md,
                        end = Spacing.sm,
                        top = Spacing.lg,
                        bottom = Spacing.md,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Text(
                        text = stringResource(game.taglineRes),
                        style = AppTextStyles.HeroTagline,
                        color = CoralBadge,
                    )
                    Text(
                        text = stringResource(game.titleRes),
                        style = MaterialTheme.typography.headlineSmall,
                        color = OceanicInk,
                    )
                    Text(
                        text = stringResource(game.bodyRes),
                        style = AppTextStyles.Caption,
                        color = InkSoft,
                    )
                    PlayChip(iconRes = game.iconRes)
                }
                MascotView(mascotResId = game.mascotRes, size = GameMascotSize)
            }
        }
        Image(
            painter = painterResource(R.drawable.img_washi_tape),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .padding(start = Spacing.lg)
                    .size(width = WashiWidth, height = WashiHeight)
                    .rotate(WASHI_TILT_DEGREES),
        )
    }
}

/** A pixel "play" tag, the game cue of the hub cards. */
@Composable
private fun PlayChip(
    @DrawableRes iconRes: Int,
) {
    val shape = PixelShape(step = 3.dp)
    Row(
        modifier =
            Modifier
                .padding(top = Spacing.xs)
                .background(DeepSeaFill, shape)
                .border(BorderStroke(Dimens.strokeThin, NightSea), shape)
                .padding(horizontal = Spacing.smd, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = TaglineCream,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = stringResource(R.string.dictation_action_open),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = OnHero,
        )
    }
}

@Preview(
    name = "Phone",
    widthDp = 380,
    heightDp = 640,
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
)
@Composable
private fun PracticeHubPhonePreview() {
    ToeicSpaceTheme { PracticeHub(games = practiceGames(onDictationClick = {})) }
}

@Preview(
    name = "Tablet",
    widthDp = 840,
    heightDp = 600,
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
)
@Composable
private fun PracticeHubTabletPreview() {
    ToeicSpaceTheme { PracticeHub(games = practiceGames(onDictationClick = {})) }
}

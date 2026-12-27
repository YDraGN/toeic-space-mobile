package com.toeicspace.android.feature.grammar.presentation.components

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.components.AppTopBar
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.SeaTurquoise
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SubtleBorder
import com.toeicspace.android.core.ui.theme.SunlitGold
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.grammar.domain.DiagramTone
import com.toeicspace.android.feature.grammar.domain.LessonPart

/*
 * The grammar roadmap is a game in a journal: notebook pages (shared NotebookPage, Playfair
 * headings, a little Dancing Script) with light pixel accents drawn here — stepped progress bars,
 * pixel stars for scores and level badges with stepped corners — over the sea background.
 */

private const val HTTP_NOT_FOUND = 404
private const val STAR_THREE = 0.9f
private const val STAR_TWO = 0.7f
private const val STAR_ONE = 0.4f
private const val MAX_STARS = 3
private val PixelGap = 2.dp

/** Plain context boxes: quiet fill and soft ink, beside the three coloured roles. */
private val SoftTone: TagTone
    @Composable @ReadOnlyComposable
    get() = TagTone(container = QuietFill, content = InkSoft)

/** Tone of a diagram box: sea for the main idea, mint for the asked slot, peach for traps. */
@Composable
@ReadOnlyComposable
internal fun DiagramTone.tone(): TagTone =
    when (this) {
        DiagramTone.MAIN -> SkyTone
        DiagramTone.FOCUS -> MintTone
        DiagramTone.TRAP -> PeachTone
        DiagramTone.SOFT -> SoftTone
    }

/** Right and wrong answers. */
internal val CorrectTone: TagTone
    @Composable @ReadOnlyComposable
    get() = MintTone

internal val WrongTone: TagTone
    @Composable @ReadOnlyComposable
    get() = BlushTone

@StringRes
internal fun LessonPart.labelRes(): Int =
    when (this) {
        LessonPart.THEORY -> R.string.grammar_part_theory
        LessonPart.VOCAB -> R.string.grammar_part_vocab
        LessonPart.EXERCISES -> R.string.grammar_part_exercises
    }

/**
 * Stars for a score, like a level cleared in a game: three from 90%, two from the pass mark (or
 * 70% without one), one from 40%.
 */
internal fun starsFor(
    score: Int,
    total: Int,
    passMark: Int? = null,
): Int {
    if (total <= 0) return 0
    val ratio = score.toFloat() / total
    val two = passMark?.let { it.toFloat() / total } ?: STAR_TWO
    return when {
        ratio >= STAR_THREE -> MAX_STARS
        ratio >= two -> 2
        ratio >= STAR_ONE -> 1
        else -> 0
    }
}

/** A sea background under the full-screen grammar pages, as on the flashcards. */
@Composable
internal fun GrammarBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.img_splash_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        content()
    }
}

/** Back button, title and an optional subtitle for the grammar pages. */
@Composable
internal fun GrammarTopBar(
    title: String,
    onBackClick: () -> Unit,
    subtitle: String? = null,
    trailing: @Composable () -> Unit = {},
) {
    AppTopBar(
        leadingContent = {
            ToeicIconButton(
                onClick = onBackClick,
                contentDescription = stringResource(id = R.string.common_action_back),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_left),
                    contentDescription = null,
                )
            }
            Column(modifier = Modifier.weight(1f).padding(start = Spacing.smd)) {
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            trailing()
        },
    )
}

/** The shared [ErrorState] with the grammar copy; a 404 says the topic is gone and has no Retry. */
@Composable
internal fun GrammarErrorState(
    error: AppError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    fullScreen: Boolean = true,
) {
    val notFound = (error as? AppError.Server)?.status == HTTP_NOT_FOUND
    ErrorState(
        error = error,
        onRetry = if (notFound) null else onRetry,
        modifier = modifier,
        fullScreen = fullScreen,
        title =
            stringResource(
                if (notFound) R.string.grammar_title_not_found else R.string.grammar_title_error,
            ),
        body = if (notFound) stringResource(R.string.grammar_body_not_found) else null,
    )
}

/**
 * A stepped progress bar made of square cells, like a game's health bar. [progress] is 0..1;
 * the last cells turn gold when the bar is full.
 */
@Composable
internal fun PixelProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    cells: Int = 20,
    height: Dp = 10.dp,
    fill: Color = SeaTurquoise,
    track: Color = SubtleBorder,
) {
    val filled = (progress.coerceIn(0f, 1f) * cells).toInt()
    val complete = filled >= cells
    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        val gap = PixelGap.toPx()
        val cell = (size.width - gap * (cells - 1)) / cells
        for (i in 0 until cells) {
            drawRect(
                color =
                    when {
                        complete -> SunlitGold
                        i < filled -> fill
                        else -> track
                    },
                topLeft = Offset(i * (cell + gap), 0f),
                size = Size(cell, size.height),
            )
        }
    }
}

/** A five-by-five pixel star; 1 marks a lit pixel. */
private val StarPixels =
    listOf(
        "00100",
        "01110",
        "11111",
        "01110",
        "01010",
    )

private fun DrawScope.drawPixelStar(
    origin: Offset,
    pixel: Float,
    color: Color,
) {
    StarPixels.forEachIndexed { y, row ->
        row.forEachIndexed { x, c ->
            if (c == '1') {
                drawRect(
                    color,
                    Offset(origin.x + x * pixel, origin.y + y * pixel),
                    Size(pixel, pixel),
                )
            }
        }
    }
}

/** Zero to three pixel stars, gold when earned. */
@Composable
internal fun PixelStars(
    stars: Int,
    modifier: Modifier = Modifier,
    starSize: Dp = 18.dp,
) {
    val description = stringResource(R.string.grammar_cd_stars, stars)
    val emptyColor = SubtleBorder
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        repeat(MAX_STARS) { i ->
            Canvas(modifier = Modifier.size(starSize)) {
                drawPixelStar(
                    Offset.Zero,
                    size.width / StarPixels.size,
                    if (i < stars) SunlitGold else emptyColor,
                )
            }
        }
    }
}

/**
 * A level badge with stepped corners, the pixel look of a game map tile: the topic code on the
 * roadmap, "CĐ04".
 */
@Composable
internal fun PixelBadge(
    text: String,
    tone: TagTone,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    Box(
        modifier =
            modifier
                .size(size)
                .drawBehind {
                    val step = PixelGap.toPx() * 2
                    // A cross of two rectangles leaves the four corners stepped.
                    drawRect(
                        tone.container,
                        Offset(step, 0f),
                        Size(this.size.width - step * 2, this.size.height),
                    )
                    drawRect(
                        tone.container,
                        Offset(0f, step),
                        Size(
                            this.size.width,
                            this.size.height - step * 2,
                        ),
                    )
                    drawRect(
                        tone.content,
                        Offset(step, this.size.height - step),
                        Size(
                            this.size.width - step * 2,
                            step,
                        ),
                    )
                },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = tone.content,
            maxLines = 1,
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun PixelAccentsPreview() {
    ToeicSpaceTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            PixelProgressBar(progress = 0.45f)
            PixelProgressBar(progress = 1f)
            PixelStars(stars = 2)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                PixelBadge(text = "CĐ01", tone = MintTone)
                PixelBadge(text = "CĐ12", tone = SkyTone)
                Text(text = "Ink", color = OceanicInk)
            }
        }
    }
}

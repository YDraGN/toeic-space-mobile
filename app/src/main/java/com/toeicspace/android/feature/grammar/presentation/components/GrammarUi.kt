package com.toeicspace.android.feature.grammar.presentation.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.MAX_STARS
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.SceneAppBar
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.components.pageBackground
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.feature.grammar.domain.DiagramTone
import com.toeicspace.android.feature.grammar.domain.LessonPart
import com.toeicspace.android.feature.grammar.domain.StageProgress

private const val HTTP_NOT_FOUND = 404
private const val STAR_THREE = 0.9f
private const val STAR_TWO = 0.7f
private const val STAR_ONE = 0.4f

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

/** How close a stage is to opening its test. */
internal fun StageProgress.unlockProgress(): Float =
    completedTopics.toFloat() / requiredTopics.coerceAtLeast(1)

@Composable
internal fun stageLockedText(status: StageProgress): String =
    stringResource(
        R.string.grammar_body_stage_locked,
        status.completedTopics,
        status.topicCount,
        status.requiredTopics,
    )

/** A sea background under the full-screen grammar pages, as on the flashcards. */
@Composable
internal fun GrammarBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxSize().pageBackground()) {
        content()
    }
}

/** Back button, title and an optional subtitle for the grammar pages. */
@Composable
internal fun GrammarTopBar(
    title: String,
    onBackClick: () -> Unit,
    subtitle: String? = null,
    compact: Boolean = false,
    scene: ToeicScene = ToeicScene.WATCHTOWER,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    SceneAppBar(
        title = title,
        onBackClick = onBackClick,
        scene = scene,
        subtitle = subtitle,
        compact = compact,
        actions = trailing,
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

/** The tile that carries a topic code on the roadmap, "CĐ04". */
@Composable
internal fun CodeTile(
    text: String,
    tone: TagTone,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = tone.container,
        border = BorderStroke(Dimens.strokeThin, tone.content),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = tone.content,
            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
        )
    }
}

@ThemePreviews
@Composable
private fun CodeTilePreview() {
    PreviewTheme {
        Row(
            modifier = Modifier.padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            CodeTile(text = "CĐ01", tone = MintTone)
            CodeTile(text = "CĐ12", tone = SkyTone)
        }
    }
}

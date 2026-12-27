package com.toeicspace.android.feature.practice.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.SceneTileContent
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone

/** Where each learning game leads. They open for guests too, like on the web. */
data class GameActions(
    val onDictationClick: () -> Unit = {},
    val onDictationStageClick: (level: Int, stage: Int, courseId: Int) -> Unit = { _, _, _ -> },
    val onVocabularyClick: () -> Unit = {},
    val onExamClick: () -> Unit = {},
    val onGrammarClick: () -> Unit = {},
    val onNewsClick: () -> Unit = {},
    val onVideoClick: () -> Unit = {},
)

/**
 * The games as islands, for the home page and the "Luyện tập" tab. Add a game here.
 * [videoNote] replaces the line of the video tile.
 */
@Composable
@ReadOnlyComposable
internal fun gameTiles(
    games: GameActions,
    videoNote: String? = null,
): List<SceneTileContent> =
    listOf(
        SceneTileContent(
            title = stringResource(R.string.game_title_dictation),
            body = stringResource(R.string.game_body_dictation),
            pictureRes = R.drawable.img_dictation_path,
            iconRes = R.drawable.ic_headphones,
            tone = SkyTone,
            onClick = games.onDictationClick,
        ),
        SceneTileContent(
            title = stringResource(R.string.game_title_vocabulary),
            body = stringResource(R.string.game_body_vocabulary),
            pictureRes = R.drawable.img_scene_watchtower,
            iconRes = R.drawable.ic_vocabulary,
            tone = MintTone,
            onClick = games.onVocabularyClick,
        ),
        SceneTileContent(
            title = stringResource(R.string.game_title_news),
            body = stringResource(R.string.game_body_news),
            pictureRes = R.drawable.img_scene_village,
            iconRes = R.drawable.ic_newspaper,
            tone = PeachTone,
            onClick = games.onNewsClick,
        ),
        SceneTileContent(
            title = stringResource(R.string.game_title_grammar),
            body = stringResource(R.string.game_body_grammar),
            pictureRes = R.drawable.img_scene_igloo,
            iconRes = R.drawable.ic_pencil,
            tone = LilacTone,
            onClick = games.onGrammarClick,
        ),
        SceneTileContent(
            title = stringResource(R.string.game_title_video),
            body = videoNote ?: stringResource(R.string.game_body_video),
            pictureRes = R.drawable.img_scene_lighthouse_noon,
            iconRes = R.drawable.ic_video,
            tone = BlushTone,
            onClick = games.onVideoClick,
        ),
    )

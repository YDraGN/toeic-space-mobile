package com.toeicspace.android.feature.practice.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.HeroButton
import com.toeicspace.android.core.ui.components.HeroCard
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.SceneTileGrid
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.SectionLink
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.components.ToeicSectionHeader
import com.toeicspace.android.core.ui.components.ToneLabel
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.HeroInks
import com.toeicspace.android.core.ui.theme.LightToeicColors
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.dictation.domain.DictationContinue
import com.toeicspace.android.feature.dictation.presentation.components.DictationContinueCard
import com.toeicspace.android.feature.main.presentation.MainTabChrome
import com.toeicspace.android.feature.main.presentation.MainTabPage
import com.toeicspace.android.feature.main.presentation.PreviewMember

private val ExamMascotSize = 88.dp

/**
 * The "Luyện tập" tab: the stage in progress, the mock tests and the learning games. Open to guests
 * too; the games save progress only for signed-in learners, like the web.
 */
@Composable
internal fun PracticeTab(
    chrome: MainTabChrome,
    games: GameActions,
    modifier: Modifier = Modifier,
    viewModel: PracticeViewModel = hiltViewModel(),
) {
    val dictation by viewModel.dictation.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    PracticePage(chrome = chrome, dictation = dictation, games = games, modifier = modifier)
}

@Composable
private fun PracticePage(
    chrome: MainTabChrome,
    dictation: DictationContinue?,
    games: GameActions,
    modifier: Modifier = Modifier,
) {
    MainTabPage(
        chrome = chrome,
        scene = ToeicScene.WINDMILL,
        title = stringResource(R.string.practice_title_hub),
        note = stringResource(R.string.practice_note_hub),
        modifier = modifier,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.md, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            if (dictation != null) {
                InProgress(dictation = dictation, games = games)
            }
            ExamRoomCard(onClick = games.onExamClick)
            ToeicSectionHeader(
                title = stringResource(R.string.practice_section_games),
                iconRes = R.drawable.ic_layout_grid,
                tone = MintTone,
            )
            SceneTileGrid(tiles = gameTiles(games))
        }
    }
}

@Composable
private fun InProgress(
    dictation: DictationContinue,
    games: GameActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        ToeicSectionHeader(
            title = stringResource(R.string.practice_section_in_progress),
            iconRes = R.drawable.ic_headphones,
        ) {
            SectionLink(
                text = stringResource(R.string.practice_action_open_map),
                onClick = games.onDictationClick,
            )
        }
        DictationContinueCard(
            dictation = dictation,
            onPlayClick = {
                games.onDictationStageClick(dictation.level, dictation.stage, dictation.courseId)
            },
        )
    }
}

@Composable
private fun ExamRoomCard(onClick: () -> Unit) {
    HeroCard(brush = HeroBrushes.Coral) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MascotView(
                mascotResId = R.drawable.oy2_determined,
                size = ExamMascotSize,
                isFloating = false,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = stringResource(R.string.practice_title_exam),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = stringResource(R.string.practice_body_exam),
                    style = MaterialTheme.typography.bodySmall,
                )
                // The card looks the same in both themes, so its labels do too.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    ToneLabel(
                        text = stringResource(R.string.practice_label_exam_questions),
                        tone = LightToeicColors.sky,
                    )
                    ToneLabel(
                        text = stringResource(R.string.practice_label_exam_minutes),
                        tone = LightToeicColors.peach,
                    )
                }
            }
        }
        HeroButton(
            text = stringResource(R.string.practice_action_enter_exam),
            onClick = onClick,
            contentColor = HeroInks.Coral,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@ScreenPreviews
@Composable
private fun PracticePagePreview() {
    PreviewTheme {
        PracticePage(
            chrome = MainTabChrome(viewer = PreviewMember, unreadCount = 3),
            dictation =
                DictationContinue(
                    level = 1,
                    stage = 4,
                    courseId = 4,
                    title = "Mệt, chán và lo lắng",
                    passed = 6,
                    total = 28,
                ),
            games = GameActions(),
        )
    }
}

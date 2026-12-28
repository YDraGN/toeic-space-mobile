package com.toeicspace.android.feature.home.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.DashedCard
import com.toeicspace.android.core.ui.components.HeroButton
import com.toeicspace.android.core.ui.components.HeroCard
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PearlStreakCard
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.SceneTileGrid
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.TaskRow
import com.toeicspace.android.core.ui.components.ToeicSectionHeader
import com.toeicspace.android.core.ui.components.ToneLabel
import com.toeicspace.android.core.ui.components.streakWeek
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.HeroInks
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.classes.domain.StudentClass
import com.toeicspace.android.feature.classes.domain.StudentClassStatus
import com.toeicspace.android.feature.course.presentation.featured.FeaturedCourses
import com.toeicspace.android.feature.dictation.domain.DictationContinue
import com.toeicspace.android.feature.dictation.presentation.components.DictationContinueCard
import com.toeicspace.android.feature.enrollment.domain.MyCourse
import com.toeicspace.android.feature.main.presentation.MainTabChrome
import com.toeicspace.android.feature.main.presentation.MainTabPage
import com.toeicspace.android.feature.main.presentation.PreviewMember
import com.toeicspace.android.feature.main.presentation.Viewer
import com.toeicspace.android.feature.main.presentation.noteRes
import com.toeicspace.android.feature.notification.presentation.NotificationAsk
import com.toeicspace.android.feature.practice.presentation.GameActions
import com.toeicspace.android.feature.practice.presentation.gameTiles
import com.toeicspace.android.feature.vocabulary.domain.ReviewSummary
import java.time.LocalDate

/** Share of the left column beside today's list, on a wide window. */
private const val PROGRESS_WEIGHT = 0.8f

private val GuestMascotSize = 112.dp

/**
 * The first tab. Member: the word streak, the dictation stage in progress, the tasks of the day and
 * the games and a look at the courses. Guest: an invitation to sign up, the same games to try and a look at the courses.
 */
@Composable
internal fun HomeTab(
    chrome: MainTabChrome,
    games: GameActions,
    onCourseClick: (courseId: String) -> Unit,
    onCourseListClick: () -> Unit,
    onStartReview: () -> Unit,
    onClassClick: (classId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (chrome.viewer) {
        Viewer.Guest ->
            GuestHome(chrome = chrome, games = games, modifier = modifier) {
                FeaturedCourses(onCourseClick = onCourseClick, onAllClick = onCourseListClick)
            }
        is Viewer.Member -> {
            val viewModel: HomeViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onRefresh() }
            NotificationAsk()
            MemberHome(
                chrome = chrome,
                state = state,
                games = games,
                tasks =
                    TaskActions(
                        onCourseClick = onCourseClick,
                        onStartReview = onStartReview,
                        onClassClick = onClassClick,
                    ),
                modifier = modifier,
            ) {
                FeaturedCourses(onCourseClick = onCourseClick, onAllClick = onCourseListClick)
            }
        }
    }
}

/** Where each row of "Nhiệm vụ hôm nay" leads. */
private data class TaskActions(
    val onCourseClick: (courseId: String) -> Unit = {},
    val onStartReview: () -> Unit = {},
    val onClassClick: (classId: String) -> Unit = {},
)

@Composable
private fun HomeColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        content = content,
    )
}

@Composable
private fun GuestHome(
    chrome: MainTabChrome,
    games: GameActions,
    modifier: Modifier = Modifier,
    courses: @Composable () -> Unit,
) {
    MainTabPage(
        chrome = chrome,
        scene = chrome.homeScene,
        title = stringResource(R.string.main_greeting_guest),
        note = stringResource(R.string.main_note_guest),
        modifier = modifier,
    ) {
        HomeColumn {
            SignUpHero(onSignUpClick = chrome.onSignUpClick)
            GamesSection(
                title = stringResource(R.string.home_section_try),
                games = games,
                videoNote = stringResource(R.string.home_note_sign_in_needed),
            )
            courses()
        }
    }
}

@Composable
private fun SignUpHero(onSignUpClick: () -> Unit) {
    HeroCard(brush = HeroBrushes.Purple) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            MascotView(
                mascotResId = R.drawable.oy2_hello,
                size = GuestMascotSize,
                isFloating = false,
            )
            Text(
                text = stringResource(R.string.home_title_guest),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.home_body_guest),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
        HeroButton(
            text = stringResource(R.string.home_action_sign_up),
            onClick = onSignUpClick,
            contentColor = HeroInks.Purple,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MemberHome(
    chrome: MainTabChrome,
    state: HomeUiState,
    games: GameActions,
    tasks: TaskActions,
    modifier: Modifier = Modifier,
    courses: @Composable () -> Unit,
) {
    val firstName = (chrome.viewer as? Viewer.Member)?.givenName.orEmpty()
    MainTabPage(
        chrome = chrome,
        scene = chrome.homeScene,
        title = stringResource(R.string.main_greeting_member, firstName),
        note = stringResource(chrome.timeOfDay.noteRes),
        showAvatar = true,
        modifier = modifier,
    ) {
        if (state.isLoading) {
            LoadingState()
        } else {
            val progress: @Composable () -> Unit = {
                state.review?.let { WordStreak(review = it) }
                state.dictation?.let { dictation ->
                    DictationContinueCard(
                        dictation = dictation,
                        onPlayClick = {
                            games.onDictationStageClick(
                                dictation.level,
                                dictation.stage,
                                dictation.courseId,
                            )
                        },
                    )
                }
            }
            val hasProgress = state.review != null || state.dictation != null
            HomeColumn {
                if (currentWindowWidth() == WindowWidth.EXPANDED && hasProgress) {
                    // Wide windows: how it is going on the left, what to do today beside it.
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        Column(
                            modifier = Modifier.weight(PROGRESS_WEIGHT),
                            verticalArrangement = Arrangement.spacedBy(Spacing.md),
                        ) { progress() }
                        Column(modifier = Modifier.weight(1f)) {
                            TodaySection(state = state, actions = tasks)
                        }
                    }
                } else {
                    progress()
                    TodaySection(state = state, actions = tasks)
                }
                GamesSection(title = stringResource(R.string.home_section_play), games = games)
                courses()
            }
        }
    }
}

/** The streak the server counts: days in a row with at least one word reviewed. */
@Composable
private fun WordStreak(review: ReviewSummary) {
    val studiedToday = review.reviewedToday > 0
    val today = LocalDate.now()
    val week =
        remember(today, review.streakDays, studiedToday) {
            streakWeek(today, streakDays = review.streakDays, studiedToday = studiedToday)
        }
    PearlStreakCard(
        days = review.streakDays,
        week = week,
        body =
            stringResource(
                if (studiedToday) R.string.home_body_streak_done else R.string.home_body_streak,
            ),
    )
}

/** What is waiting today. A row whose data is missing or failed is simply left out. */
@Composable
private fun TodaySection(
    state: HomeUiState,
    actions: TaskActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        ToeicSectionHeader(
            title = stringResource(R.string.home_title_today),
            iconRes = R.drawable.ic_target,
            tone = PeachTone,
        ) {
            if (state.openTasks > 0) {
                ToneLabel(
                    text = stringResource(R.string.home_label_today_tasks, state.openTasks),
                    tone = PeachTone,
                )
            }
        }
        val review = state.review
        if (state.showReview && review != null) {
            ReviewRow(review = review, isDone = state.reviewDone, onClick = actions.onStartReview)
        }
        state.course?.let { course ->
            TaskRow(
                title = stringResource(R.string.home_title_continue_course),
                body = course.title,
                iconRes = R.drawable.ic_graduation_cap,
                tone = LilacTone,
                actionText = stringResource(R.string.home_action_continue_course),
                onClick = { actions.onCourseClick(course.courseId) },
            )
        }
        state.classes.firstOrNull()?.let { first ->
            TaskRow(
                title = stringResource(R.string.home_title_my_classes),
                body =
                    if (first.status == StudentClassStatus.PAUSED) {
                        stringResource(R.string.home_value_class_paused, first.name)
                    } else {
                        first.name
                    },
                iconRes = R.drawable.ic_users,
                tone = SkyTone,
                actionText = stringResource(R.string.home_action_open_classes),
                onClick = { actions.onClassClick(first.id) },
            )
        }
        if (state.isEmpty) {
            DashedCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.home_body_today_empty),
                    style = MaterialTheme.typography.labelMedium,
                    color = LocalToeicColors.current.inkSoft,
                )
            }
        }
    }
}

@Composable
private fun ReviewRow(
    review: ReviewSummary,
    isDone: Boolean,
    onClick: () -> Unit,
) {
    TaskRow(
        title =
            if (isDone) {
                stringResource(R.string.home_title_review_done)
            } else {
                stringResource(R.string.home_title_due_words, review.due)
            },
        body = stringResource(R.string.home_body_reviewed_today, review.reviewedToday),
        iconRes = R.drawable.ic_vocabulary,
        tone = MintTone,
        actionText = stringResource(R.string.home_action_review_now),
        onClick = onClick,
        isDone = isDone,
    )
}

/** [videoNote] takes the place of the video tile's line for a guest. */
@Composable
private fun GamesSection(
    title: String,
    games: GameActions,
    videoNote: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        ToeicSectionHeader(title = title, iconRes = R.drawable.ic_play, tone = PeachTone)
        SceneTileGrid(tiles = gameTiles(games, videoNote = videoNote))
    }
}

private val PreviewToday =
    HomeUiState(
        isLoading = false,
        course =
            MyCourse(
                courseId = "c1",
                title = "TOEIC 650+ Listening & Reading",
                shortDescription = null,
                thumbnailUrl = null,
                enrolledAt = null,
            ),
        review =
            ReviewSummary(
                due = 12,
                reviewedToday = 3,
                dailyGoal = 20,
                streakDays = 4,
                mistakes = 2,
                learned = 120,
                activeReview = null,
            ),
        classes =
            listOf(
                StudentClass(
                    id = "k1",
                    code = "T650",
                    name = "TOEIC 650 – Tối 2-4-6",
                    description = null,
                    status = StudentClassStatus.ACTIVE,
                    startDate = null,
                    endDate = null,
                    teacherName = "Cô Hà",
                    hasTeacher = true,
                ),
            ),
        dictation =
            DictationContinue(
                level = 1,
                stage = 3,
                courseId = 3,
                title = "Mệt, chán và lo lắng",
                passed = 9,
                total = 29,
            ),
    )

@Preview(name = "Tablet", widthDp = 1184, heightDp = 800)
@ScreenPreviews
@Composable
private fun MemberHomePreview() {
    PreviewTheme {
        MemberHome(
            chrome = MainTabChrome(viewer = PreviewMember, unreadCount = 3),
            state = PreviewToday,
            games = GameActions(),
            tasks = TaskActions(),
        ) {}
    }
}

@ScreenPreviews
@Composable
private fun MemberHomeEmptyPreview() {
    PreviewTheme {
        MemberHome(
            chrome = MainTabChrome(viewer = PreviewMember),
            state = HomeUiState(isLoading = false),
            games = GameActions(),
            tasks = TaskActions(),
        ) {}
    }
}

@ScreenPreviews
@Composable
private fun GuestHomePreview() {
    PreviewTheme {
        GuestHome(chrome = MainTabChrome(viewer = Viewer.Guest), games = GameActions()) {}
    }
}

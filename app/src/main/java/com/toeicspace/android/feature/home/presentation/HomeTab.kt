package com.toeicspace.android.feature.home.presentation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PearlStreakCard
import com.toeicspace.android.core.ui.components.SAMPLE_STREAK_DAYS
import com.toeicspace.android.core.ui.components.SignInRequiredState
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicChip
import com.toeicspace.android.core.ui.components.ToeicChipStyle
import com.toeicspace.android.core.ui.components.streakWeek
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.BrandBlue
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HeroGradientBrush
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TaglineCream
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.core.ui.theme.hardShadow
import com.toeicspace.android.feature.classes.domain.StudentClass
import com.toeicspace.android.feature.classes.domain.StudentClassStatus
import com.toeicspace.android.feature.enrollment.domain.MyCourse
import com.toeicspace.android.feature.main.presentation.Viewer
import com.toeicspace.android.feature.vocabulary.domain.ReviewSource
import com.toeicspace.android.feature.vocabulary.domain.ReviewSummary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HeroShape = RoundedCornerShape(20.dp)
private val HeroMascotSize = 116.dp
private val BenefitCardWidth = 156.dp
private val BenefitIconSize = 40.dp
private val TodayRowShape = RoundedCornerShape(14.dp)
private val CheckboxSize = 22.dp
private val WashiWidth = 96.dp
private val WashiHeight = 19.dp
private val SectionGap = Spacing.md + Spacing.xs

private val VietnameseDate = DateTimeFormatter.ofPattern("EEEE, dd/MM", Locale.forLanguageTag("vi"))

/**
 * Guest: a welcome hero, what the app offers and the sign-up card. Member: the "Registered" variant
 * from screens-flow §5.2 with the day's real tasks (course, review, classes, dictation).
 */
@Composable
internal fun HomeTab(
    viewer: Viewer,
    onSignUpClick: () -> Unit,
    onSignInClick: () -> Unit,
    onExploreClick: () -> Unit,
    modifier: Modifier = Modifier,
    onCourseClick: (courseId: String) -> Unit = {},
    onStartReview: (source: ReviewSource) -> Unit = {},
    onMyClassesClick: () -> Unit = {},
    onDictationStageClick: (level: Int, stage: Int, courseId: Int) -> Unit = { _, _, _ -> },
    onPracticeClick: () -> Unit = {},
) {
    when (viewer) {
        Viewer.Guest ->
            GuestHome(
                onSignUpClick = onSignUpClick,
                onSignInClick = onSignInClick,
                onExploreClick = onExploreClick,
                modifier = modifier,
            )
        is Viewer.Member -> {
            val viewModel: HomeViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onRefresh() }
            RegisteredHome(
                state = state,
                actions =
                    TodayActions(
                        onCourseClick = onCourseClick,
                        onStartReview = { onStartReview(ReviewSource.DUE) },
                        onMyClassesClick = onMyClassesClick,
                        onDictationClick = { d ->
                            onDictationStageClick(d.level, d.stage, d.courseId)
                        },
                        onPracticeClick = onPracticeClick,
                    ),
                modifier = modifier,
            )
        }
    }
}

/** Where each "Hôm nay" row leads. */
internal data class TodayActions(
    val onCourseClick: (courseId: String) -> Unit = {},
    val onStartReview: () -> Unit = {},
    val onMyClassesClick: () -> Unit = {},
    val onDictationClick: (HomeDictation) -> Unit = {},
    val onPracticeClick: () -> Unit = {},
)

@Composable
private fun GuestHome(
    onSignUpClick: () -> Unit,
    onSignInClick: () -> Unit,
    onExploreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = Spacing.sm, bottom = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(SectionGap),
    ) {
        WelcomeHero(
            onStartClick = onSignUpClick,
            modifier = Modifier.padding(horizontal = Spacing.md),
        )
        BenefitsSection()
        SignUpCard(
            onSignUpClick = onSignUpClick,
            onSignInClick = onSignInClick,
            onExploreClick = onExploreClick,
            modifier = Modifier.padding(horizontal = Spacing.md),
        )
    }
}

@Composable
private fun WelcomeHero(
    onStartClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .hardShadow(HeroShape)
                .clip(HeroShape)
                .background(HeroGradientBrush)
                .border(Dimens.strokeThin, CardBorder, HeroShape)
                .padding(
                    start = Spacing.md + Spacing.xs,
                    end = Spacing.sm,
                    top = Spacing.md,
                    bottom = Spacing.md,
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                text = stringResource(id = R.string.home_hero_tagline),
                style = AppTextStyles.HeroTagline,
                color = TaglineCream,
            )
            Text(
                text = stringResource(id = R.string.home_hero_title),
                style = MaterialTheme.typography.headlineMedium,
                color = OnHero,
            )
            Surface(
                onClick = onStartClick,
                shape = PillShape,
                color = OnHero,
                contentColor = BrandBlue,
                modifier = Modifier.padding(top = Spacing.xs),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.smd),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(id = R.string.home_action_start),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Icon(
                        painter = painterResource(id = R.drawable.ic_chevron_right),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        MascotView(mascotResId = R.drawable.oy2_hello, size = HeroMascotSize)
    }
}

private data class Benefit(
    @param:DrawableRes val iconRes: Int,
    val iconTint: Color?,
    val iconBackground: Color,
    @param:StringRes val titleRes: Int,
    @param:StringRes val bodyRes: Int,
)

@Composable
@ReadOnlyComposable
private fun benefits(): List<Benefit> =
    listOf(
        Benefit(
            R.drawable.ic_practice,
            AccentBlue,
            SkyTone.container,
            R.string.home_benefit_practice,
            R.string.home_benefit_practice_body,
        ),
        // The pearl icon carries its own colors.
        Benefit(
            R.drawable.ic_glowing_pearl,
            null,
            BlushTone.container,
            R.string.home_benefit_streak,
            R.string.home_benefit_streak_body,
        ),
        Benefit(
            R.drawable.ic_explore,
            AccentBlue,
            PeachTone.container,
            R.string.home_benefit_roadmap,
            R.string.home_benefit_roadmap_body,
        ),
        Benefit(
            R.drawable.ic_vocabulary,
            AccentBlue,
            SkyTone.container,
            R.string.home_benefit_vocabulary,
            R.string.home_benefit_vocabulary_body,
        ),
    )

@Composable
private fun BenefitsSection(modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        Text(
            text = stringResource(id = R.string.home_title_benefits),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = Spacing.md),
        )
        // A plain scrolling row rather than a LazyRow: with four items, IntrinsicSize.Max can give
        // every card the height of the tallest one, so they line up without a fixed height. The
        // padding sits inside the scroll so the first card lines up and the last one can peek.
        Row(
            modifier =
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .height(IntrinsicSize.Max)
                    .padding(start = Spacing.md, end = Spacing.md, bottom = Spacing.smd),
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            benefits().forEach { benefit ->
                BenefitCard(benefit = benefit, modifier = Modifier.fillMaxHeight())
            }
        }
    }
}

@Composable
private fun BenefitCard(
    benefit: Benefit,
    modifier: Modifier = Modifier,
) {
    ToeicCard(modifier = modifier.width(BenefitCardWidth)) {
        Box(
            modifier =
                Modifier
                    .size(BenefitIconSize)
                    .background(benefit.iconBackground, RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (benefit.iconTint != null) {
                Icon(
                    painter = painterResource(id = benefit.iconRes),
                    contentDescription = null,
                    tint = benefit.iconTint,
                    modifier = Modifier.size(22.dp),
                )
            } else {
                Image(
                    painter = painterResource(id = benefit.iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Text(
            text = stringResource(id = benefit.titleRes),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(id = benefit.bodyRes),
            style = AppTextStyles.Caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SignUpCard(
    onSignUpClick: () -> Unit,
    onSignInClick: () -> Unit,
    onExploreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ToeicCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Spacing.md + Spacing.xs),
    ) {
        SignInRequiredState(
            onSignUpClick = onSignUpClick,
            onSignInClick = onSignInClick,
            title = stringResource(id = R.string.home_title_guest),
            body = stringResource(id = R.string.home_body_guest),
            fullScreen = false,
            mascotResId = R.drawable.oy2_cheer,
        ) {
            TextButton(onClick = onExploreClick) {
                Text(
                    text = stringResource(id = R.string.home_action_explore_first),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun RegisteredHome(
    state: HomeUiState,
    actions: TodayActions,
    modifier: Modifier = Modifier,
) {
    val today = remember { LocalDate.now() }
    // No streak API yet: a sample streak, so the studied-day marks show.
    val week = remember(today) { streakWeek(today, SAMPLE_STREAK_DAYS) }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.md)
                .padding(top = Spacing.sm, bottom = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(SectionGap),
    ) {
        PearlStreakCard(
            days = SAMPLE_STREAK_DAYS,
            week = week,
            body = stringResource(id = R.string.home_body_streak),
        )
        TodayJournalCard(date = today, state = state, actions = actions)
    }
}

/**
 * The day's page in the learner's journal: carry on with the newest course, the words due for
 * review, the classes in progress and the dictation stage. A row whose data is missing or failed
 * is simply left out.
 */
@Composable
private fun TodayJournalCard(
    date: LocalDate,
    state: HomeUiState,
    actions: TodayActions,
    modifier: Modifier = Modifier,
) {
    val dateLabel =
        remember(date) {
            VietnameseDate
                .format(
                    date,
                ).replaceFirstChar { it.titlecase(Locale.forLanguageTag("vi")) }
        }

    // The tape overlaps the card's top edge, so it sits outside the card's clip.
    Box(modifier = modifier.fillMaxWidth()) {
        ToeicCard(
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.sm),
            containerColor = CardSurface,
            contentPadding =
                PaddingValues(
                    start = Spacing.md,
                    end = Spacing.md,
                    top = Spacing.lg,
                    bottom = Spacing.md,
                ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dateLabel,
                        style = AppTextStyles.Caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(id = R.string.home_title_today),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (state.openTasks > 0) {
                    ToeicChip(
                        text =
                            stringResource(
                                id = R.string.home_label_today_tasks,
                                state.openTasks,
                            ),
                        style = ToeicChipStyle.NOTICE,
                    )
                }
            }
            TodayRows(state = state, actions = actions)
        }
        Image(
            painter = painterResource(id = R.drawable.img_washi_tape),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .offset(x = Spacing.lg)
                    .size(width = WashiWidth, height = WashiHeight)
                    .rotate(-4f),
        )
    }
}

@Composable
private fun TodayRows(
    state: HomeUiState,
    actions: TodayActions,
) {
    if (state.isLoading) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(Spacing.md),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(Dimens.progressSm),
                strokeWidth = Dimens.strokeThin,
            )
        }
        return
    }
    state.course?.let { course ->
        TodayRow(
            title = stringResource(id = R.string.home_title_continue_course),
            body = course.title,
            iconRes = R.drawable.ic_book_open,
            actionText = stringResource(id = R.string.home_action_continue_course),
            onAction = { actions.onCourseClick(course.courseId) },
        )
    }
    val review = state.review
    if (state.showReview && review != null) {
        val done = state.reviewDone
        TodayRow(
            title = stringResource(id = R.string.home_title_due_words),
            body =
                if (done) {
                    stringResource(id = R.string.home_body_review_done, review.reviewedToday)
                } else {
                    stringResource(id = R.string.home_body_due_words, review.due)
                },
            iconRes = R.drawable.ic_vocabulary,
            done = done,
            actionText = if (done) null else stringResource(id = R.string.home_action_review_now),
            onAction = actions.onStartReview,
        )
    }
    state.classes.firstOrNull()?.let { first ->
        val name =
            if (first.status == StudentClassStatus.PAUSED) {
                stringResource(id = R.string.home_value_class_paused, first.name)
            } else {
                first.name
            }
        TodayRow(
            title = stringResource(id = R.string.home_title_my_classes),
            body =
                if (state.classes.size > 1) {
                    stringResource(
                        id = R.string.home_body_my_classes_more,
                        name,
                        state.classes.size - 1,
                    )
                } else {
                    name
                },
            iconRes = R.drawable.ic_users,
            actionText = stringResource(id = R.string.home_action_open_classes),
            onAction = actions.onMyClassesClick,
        )
    }
    state.dictation?.let { dictation ->
        TodayRow(
            title = stringResource(id = R.string.home_title_dictation),
            body =
                stringResource(
                    id = R.string.home_body_dictation,
                    dictation.level,
                    dictation.stage,
                    dictation.passed,
                    dictation.total,
                ),
            iconRes = R.drawable.ic_headphones,
            actionText = stringResource(id = R.string.home_action_play_dictation),
            onAction = { actions.onDictationClick(dictation) },
        )
    }
    if (state.isEmpty) {
        Text(
            text = stringResource(id = R.string.home_body_today_empty),
            style = AppTextStyles.Caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = actions.onPracticeClick) {
            Text(
                text = stringResource(id = R.string.home_action_go_practice),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

/** One task of the day: a tick box, what to do, and the button that opens it. */
@Composable
private fun TodayRow(
    title: String,
    body: String,
    @DrawableRes iconRes: Int,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    done: Boolean = false,
) {
    val doneDescription = stringResource(id = R.string.home_cd_task_done)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(TodayRowShape)
                .background(QuietFill)
                .border(Dimens.strokeThin, CardBorder, TodayRowShape)
                .clickable(enabled = actionText != null, onClick = onAction)
                .padding(horizontal = Spacing.smd, vertical = Spacing.smd),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(CheckboxSize)
                    .then(
                        if (done) {
                            Modifier
                                .background(MintTone.container, RoundedCornerShape(7.dp))
                                .semantics { contentDescription = doneDescription }
                        } else {
                            Modifier.border(
                                2.dp,
                                AccentBlue.copy(alpha = 0.55f),
                                RoundedCornerShape(7.dp),
                            )
                        },
                    ),
            contentAlignment = Alignment.Center,
        ) {
            if (done) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_check),
                    contentDescription = null,
                    tint = MintTone.content,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.space2),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = AccentBlue,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = body,
                style = AppTextStyles.Caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (actionText != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = AccentBlue,
            )
        }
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
            HomeDictation(
                level = 1,
                stage = 3,
                courseId = 3,
                title = "Mệt, chán và lo lắng",
                passed = 9,
                total = 29,
            ),
    )

@Preview(name = "Member", showBackground = true, backgroundColor = 0xFFE7FAFF, heightDp = 900)
@Composable
private fun HomeTabMemberPreview() {
    ToeicSpaceTheme { RegisteredHome(state = PreviewToday, actions = TodayActions()) }
}

@Preview(
    name = "Member tablet",
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
    widthDp = 840,
    heightDp = 700,
)
@Composable
private fun HomeTabMemberTabletPreview() {
    val reviewed = PreviewToday.review?.copy(due = 0)
    ToeicSpaceTheme {
        RegisteredHome(state = PreviewToday.copy(review = reviewed), actions = TodayActions())
    }
}

@Preview(name = "Member loading", showBackground = true, backgroundColor = 0xFFE7FAFF)
@Composable
private fun HomeTabMemberLoadingPreview() {
    ToeicSpaceTheme { RegisteredHome(state = HomeUiState(), actions = TodayActions()) }
}

@Preview(name = "Member empty", showBackground = true, backgroundColor = 0xFFE7FAFF)
@Composable
private fun HomeTabMemberEmptyPreview() {
    ToeicSpaceTheme {
        RegisteredHome(state = HomeUiState(isLoading = false), actions = TodayActions())
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFE7FAFF, heightDp = 1100)
@Composable
private fun HomeTabGuestPreview() {
    ToeicSpaceTheme {
        HomeTab(
            viewer = Viewer.Guest,
            onSignUpClick = {},
            onSignInClick = {},
            onExploreClick = {},
        )
    }
}

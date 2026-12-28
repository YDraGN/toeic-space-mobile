package com.toeicspace.android.feature.course.presentation.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.course.domain.CourseExamType
import com.toeicspace.android.feature.course.domain.CourseLevel
import com.toeicspace.android.feature.course.domain.CoursePrice
import com.toeicspace.android.feature.course.domain.CourseSummary

private val SideCoverWidth = 104.dp
private val SideCardMinHeight = 92.dp
private val TileWidth = 214.dp
private val TileCoverHeight = 84.dp
private const val TITLE_MAX_LINES = 2
private const val TAG_MAX_ROWS = 3

/**
 * The card of a course in a list: the cover fills the left side from edge to edge, [content] sits
 * beside it. The text decides the height, whatever the picture's own size.
 */
@Composable
internal fun CourseSideCard(
    imageUrl: String?,
    title: String,
    seed: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onCoverError: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    ToeicCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(),
        onClick = onClick,
    ) {
        Box {
            Row(modifier = Modifier.matchParentSize()) {
                CourseCover(
                    imageUrl = imageUrl,
                    courseTitle = title,
                    seed = seed,
                    shape = RectangleShape,
                    aspectRatio = null,
                    onImageError = onCoverError,
                    modifier = Modifier.width(SideCoverWidth).fillMaxHeight(),
                )
                VerticalDivider(
                    thickness = Dimens.strokeThin,
                    color = LocalToeicColors.current.line,
                )
            }
            Column(
                modifier =
                    Modifier
                        .padding(start = SideCoverWidth + Dimens.strokeThin)
                        .fillMaxWidth()
                        .heightIn(min = SideCardMinHeight)
                        .padding(horizontal = Spacing.smd, vertical = Spacing.smd),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.CenterVertically),
                content = content,
            )
        }
    }
}

/** A course in the catalog: cover on the left, then the title, its tags and a large price. */
@Composable
fun CourseCard(
    course: CourseSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CourseSideCard(
        imageUrl = course.thumbnailUrl,
        title = course.title,
        seed = course.id,
        onClick = onClick,
        modifier = modifier,
    ) {
        Text(
            text = course.title,
            style = MaterialTheme.typography.titleMedium,
            color = LocalToeicColors.current.ink,
            maxLines = TITLE_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
        )
        CourseTags(course = course)
        CoursePriceText(price = course.price, style = AppTextStyles.PriceBar)
    }
}

/**
 * A course as a narrow, tall tile: the cover on top from edge to edge, then tags, title and price.
 * Every tile keeps room for [TAG_MAX_ROWS] rows of tags and a full title, so the price always sits
 * at the same place at the bottom. In a row as tall as its tallest tile (`IntrinsicSize.Max`), pass
 * `fillMaxHeight`.
 */
@Composable
fun CourseTileCard(
    course: CourseSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ToeicCard(
        modifier = modifier,
        contentPadding = PaddingValues(),
        itemSpacing = 0.dp,
        onClick = onClick,
    ) {
        CourseCover(
            imageUrl = course.thumbnailUrl,
            courseTitle = course.title,
            seed = course.id,
            shape = RectangleShape,
            aspectRatio = null,
            modifier = Modifier.fillMaxWidth().height(TileCoverHeight),
        )
        HorizontalDivider(
            thickness = Dimens.strokeThin,
            color = LocalToeicColors.current.line,
        )
        Column(
            modifier = Modifier.weight(1f).padding(Spacing.smd),
            verticalArrangement = Arrangement.spacedBy(Spacing.space6),
        ) {
            // Weighted, so the price below is measured first and is never cut off.
            Column(
                modifier = Modifier.weight(1f).heightIn(min = tileInfoMinHeight()),
                verticalArrangement = Arrangement.spacedBy(Spacing.space6),
            ) {
                CourseTags(course = course)
                Text(
                    text = course.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = LocalToeicColors.current.ink,
                    maxLines = TITLE_MAX_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            CoursePriceText(price = course.price)
        }
    }
}

/** Room for [TAG_MAX_ROWS] rows of tags and a title of [TITLE_MAX_LINES] lines, at any font size. */
@Composable
private fun tileInfoMinHeight(): Dp {
    val typography = MaterialTheme.typography
    return with(LocalDensity.current) {
        val tagRow = typography.labelSmall.lineHeight.toDp() + Spacing.space2 * 2
        val title = typography.titleSmall.lineHeight.toDp() * TITLE_MAX_LINES
        // One gap after each row of tags, the last one before the title.
        (tagRow + Spacing.space6) * TAG_MAX_ROWS + title
    }
}

/** Course tiles in a row that scrolls sideways, all as tall as the tallest. */
@Composable
internal fun CourseTileRow(
    courses: List<CourseSummary>,
    onCourseClick: (courseId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Not lazy: a handful of tiles, and this way they can share one height.
    Row(
        modifier =
            modifier
                .horizontalScroll(rememberScrollState())
                .height(IntrinsicSize.Max)
                // Room for the shadows, which the scroll container would cut off.
                .padding(end = Spacing.xs, bottom = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        courses.forEach { course ->
            CourseTileCard(
                course = course,
                onClick = { onCourseClick(course.id) },
                modifier = Modifier.width(TileWidth).fillMaxHeight(),
            )
        }
    }
}

/** Exam, level, target score and seats, whichever the course has, in [TAG_MAX_ROWS] rows at most. */
@Composable
private fun CourseTags(course: CourseSummary) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.space6),
        verticalArrangement = Arrangement.spacedBy(Spacing.space6),
        maxLines = TAG_MAX_ROWS,
    ) {
        course.examType?.let { ExamTypeBadge(examType = it) }
        course.level?.let { CourseLevelBadge(level = it) }
        course.targetScore?.let {
            ToneBadge(
                text = stringResource(R.string.course_label_target, it),
                tone = PeachTone,
                iconRes = R.drawable.ic_target,
            )
        }
        SeatsLabel(remainingSeats = course.remainingSeats)
    }
}

/** Seats left for a course with a seat limit; nothing for one without. */
@Composable
fun SeatsLabel(
    remainingSeats: Int?,
    modifier: Modifier = Modifier,
) {
    if (remainingSeats == null) return
    val soldOut = remainingSeats <= 0
    ToneBadge(
        text =
            if (soldOut) {
                stringResource(R.string.course_label_sold_out)
            } else {
                stringResource(R.string.course_label_seats_left, remainingSeats)
            },
        tone = if (soldOut) BlushTone else LilacTone,
        iconRes = R.drawable.ic_users,
        modifier = modifier,
    )
}

internal val PreviewCourses =
    listOf(
        CourseSummary(
            id = "1",
            title = "TOEIC 450+ Nền tảng",
            shortDescription = "Ôn ngữ pháp gốc và từ vựng cốt lõi cho người mới bắt đầu.",
            thumbnailUrl = null,
            examType = CourseExamType.LISTENING_READING,
            level = CourseLevel.BEGINNER,
            targetScore = 450,
            price = CoursePrice(amount = 0, currency = "VND"),
            capacity = null,
            remainingSeats = null,
        ),
        CourseSummary(
            id = "2",
            title = "Bứt phá Listening Part 3–4",
            shortDescription = "Bắt bẫy hội thoại dài, 12 đề rút gọn kèm giải thích.",
            thumbnailUrl = null,
            examType = CourseExamType.LISTENING_READING,
            level = CourseLevel.INTERMEDIATE,
            targetScore = 650,
            price = CoursePrice(amount = 499_000, currency = "VND"),
            capacity = 40,
            remainingSeats = 40,
        ),
        CourseSummary(
            id = "3",
            title = "Speaking & Writing khởi động",
            shortDescription = "Làm quen 11 câu Speaking và 8 câu Writing.",
            thumbnailUrl = null,
            examType = CourseExamType.SPEAKING_WRITING,
            level = CourseLevel.BEGINNER,
            targetScore = null,
            price = CoursePrice(amount = 899_000, currency = "VND"),
            capacity = 30,
            remainingSeats = 0,
        ),
    )

@Preview(showBackground = true, backgroundColor = 0xFFE7FAFF, widthDp = 360)
@Composable
private fun CourseCardPreview() {
    ToeicSpaceTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            PreviewCourses.forEach { CourseCard(course = it, onClick = {}) }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFE7FAFF, widthDp = 820)
@Composable
private fun CourseTileCardPreview() {
    ToeicSpaceTheme {
        Row(
            modifier = Modifier.padding(Spacing.md).height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            PreviewCourses.forEach {
                CourseTileCard(
                    course = it,
                    onClick = {},
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

package com.toeicspace.android.feature.course.presentation.featured

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.SectionLink
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToeicSectionHeader
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.course.domain.CourseSummary
import com.toeicspace.android.feature.course.presentation.components.CourseTileCard
import com.toeicspace.android.feature.course.presentation.components.PreviewCourses

private val CardWidth = 240.dp

/** "Khóa học nổi bật": a row of course tiles with a link to the whole catalog. */
@Composable
internal fun FeaturedCourses(
    onCourseClick: (courseId: String) -> Unit,
    onAllClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FeaturedCoursesViewModel = hiltViewModel(),
) {
    val courses by viewModel.courses.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    FeaturedCourseRow(
        courses = courses,
        onCourseClick = onCourseClick,
        onAllClick = onAllClick,
        modifier = modifier,
    )
}

/** The header stays without [courses]: its link is the only way to the catalog on the page. */
@Composable
private fun FeaturedCourseRow(
    courses: List<CourseSummary>,
    onCourseClick: (courseId: String) -> Unit,
    onAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        ToeicSectionHeader(
            title = stringResource(R.string.course_title_featured),
            iconRes = R.drawable.ic_graduation_cap,
            tone = LilacTone,
        ) {
            SectionLink(text = stringResource(R.string.common_action_see_all), onClick = onAllClick)
        }
        if (courses.isNotEmpty()) {
            // Not lazy: a handful of tiles, and this way they all get the height of the tallest.
            Row(
                modifier =
                    Modifier
                        .horizontalScroll(rememberScrollState())
                        .height(IntrinsicSize.Max)
                        .padding(end = Spacing.xs, bottom = Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                courses.forEach { course ->
                    CourseTileCard(
                        course = course,
                        onClick = { onCourseClick(course.id) },
                        modifier = Modifier.width(CardWidth).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun FeaturedCourseRowPreview() {
    PreviewTheme {
        FeaturedCourseRow(
            courses = PreviewCourses,
            onCourseClick = {},
            onAllClick = {},
            modifier = Modifier.padding(Spacing.md),
        )
    }
}

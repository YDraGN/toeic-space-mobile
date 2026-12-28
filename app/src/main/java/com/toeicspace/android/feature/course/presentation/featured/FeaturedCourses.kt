package com.toeicspace.android.feature.course.presentation.featured

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.SectionLink
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToeicSectionHeader
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.course.domain.CourseSummary
import com.toeicspace.android.feature.course.presentation.components.CourseTileRow
import com.toeicspace.android.feature.course.presentation.components.PreviewCourses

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

/**
 * [courses] is null while they load or after a failure: the header stays then, its link is the only
 * way to the catalog on the page. An empty list means there are no courses at the moment.
 */
@Composable
private fun FeaturedCourseRow(
    courses: List<CourseSummary>?,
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
        when {
            courses == null -> Unit
            courses.isEmpty() ->
                EmptyState(
                    title = stringResource(R.string.course_title_featured_empty),
                    body = stringResource(R.string.course_body_empty),
                    mascotResId = R.drawable.oy2_waiting,
                    fullScreen = false,
                )
            else -> CourseTileRow(courses = courses, onCourseClick = onCourseClick)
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

@ThemePreviews
@Composable
private fun FeaturedCourseRowEmptyPreview() {
    PreviewTheme {
        FeaturedCourseRow(
            courses = emptyList(),
            onCourseClick = {},
            onAllClick = {},
            modifier = Modifier.padding(Spacing.md),
        )
    }
}

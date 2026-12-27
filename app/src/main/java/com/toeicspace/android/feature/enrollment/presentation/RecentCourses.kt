package com.toeicspace.android.feature.enrollment.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.DashedCard
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SectionLink
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToeicSectionHeader
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.enrollment.domain.MyCourse

/** "Khóa học của tôi" on the "Lớp học" tab: the newest courses, then the way to find another. */
@Composable
internal fun RecentCourses(
    onCourseClick: (courseId: String) -> Unit,
    onAllClick: () -> Unit,
    onFindClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecentCoursesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    RecentCourseList(
        state = state,
        onCourseClick = onCourseClick,
        onAllClick = onAllClick,
        onFindClick = onFindClick,
        modifier = modifier,
    )
}

@Composable
private fun RecentCourseList(
    state: RecentCoursesUiState,
    onCourseClick: (courseId: String) -> Unit,
    onAllClick: () -> Unit,
    onFindClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        ToeicSectionHeader(
            title = stringResource(R.string.my_courses_title),
            iconRes = R.drawable.ic_graduation_cap,
            tone = LilacTone,
        ) {
            if (state.totalCount > 0) {
                SectionLink(
                    text = stringResource(R.string.common_action_see_all_count, state.totalCount),
                    onClick = onAllClick,
                )
            }
        }
        state.courses.forEach { course ->
            MyCourseCard(
                course = course,
                onClick = { onCourseClick(course.courseId) },
                // A broken cover shows its gradient; the next visit asks for fresh links.
                onCoverError = {},
            )
        }
        if (state.isLoaded && state.courses.isEmpty()) {
            DashedCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.my_courses_title_empty),
                    style = MaterialTheme.typography.labelMedium,
                    color = LocalToeicColors.current.inkSoft,
                )
            }
        }
        SecondaryButton(
            text = stringResource(R.string.course_action_find),
            onClick = onFindClick,
            compact = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@ThemePreviews
@Composable
private fun RecentCourseListPreview() {
    val course =
        MyCourse(
            courseId = "c1",
            title = "Bứt phá 650+",
            shortDescription = null,
            thumbnailUrl = null,
            enrolledAt = null,
        )
    PreviewTheme {
        RecentCourseList(
            state =
                RecentCoursesUiState(
                    courses =
                        listOf(
                            course,
                            course.copy(courseId = "c2", title = "Luyện đề cấp tốc"),
                        ),
                    totalCount = 4,
                    isLoaded = true,
                ),
            onCourseClick = {},
            onAllClick = {},
            onFindClick = {},
            modifier = Modifier.padding(Spacing.md),
        )
    }
}

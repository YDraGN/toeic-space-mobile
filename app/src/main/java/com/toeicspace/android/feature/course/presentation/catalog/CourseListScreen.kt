package com.toeicspace.android.feature.course.presentation.catalog

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.SceneTopBar
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.components.ToeicScenePage
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.feature.course.presentation.components.PreviewCourses

/** The public course catalog, open to everyone, above the shell. */
@Composable
internal fun CourseListRoute(
    onBackClick: () -> Unit,
    onCourseClick: (courseId: String) -> Unit,
    viewModel: CourseCatalogViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    val actions =
        remember(viewModel, onCourseClick) {
            CourseCatalogActions(
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onSearchSubmit = viewModel::onSearchSubmit,
                onExamTypeSelect = viewModel::onExamTypeSelect,
                onLevelSelect = viewModel::onLevelSelect,
                onTargetScoreSelect = viewModel::onTargetScoreSelect,
                onClearFilters = viewModel::onClearFilters,
                onRetry = viewModel::onRetry,
                onRefresh = viewModel::onRefresh,
                onLoadMore = viewModel::onLoadMore,
                onRetryLoadMore = viewModel::onRetryLoadMore,
                onCourseClick = onCourseClick,
            )
        }
    CourseListScreen(state = state, actions = actions, onBackClick = onBackClick)
}

@Composable
private fun CourseListScreen(
    state: CourseCatalogUiState,
    actions: CourseCatalogActions,
    onBackClick: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom),
    ) { innerPadding ->
        ToeicScenePage(
            scene = ToeicScene.LIGHTHOUSE_MORNING,
            header = {
                SceneTopBar(
                    title = stringResource(R.string.course_title_list),
                    onBackClick = onBackClick,
                )
            },
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        ) {
            CourseCatalogContent(
                state = state,
                actions = actions,
                windowWidth = currentWindowWidth(),
            )
        }
    }
}

@ScreenPreviews
@Composable
private fun CourseListScreenPreview() {
    PreviewTheme {
        CourseListScreen(
            state = CourseCatalogUiState(courses = PreviewCourses, isLoading = false),
            actions = CourseCatalogActions(),
            onBackClick = {},
        )
    }
}

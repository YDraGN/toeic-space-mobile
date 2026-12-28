package com.toeicspace.android.feature.main.navigation

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.toeicspace.android.core.ui.components.BottomNavTab
import com.toeicspace.android.feature.classes.navigation.ClassesTabEntry
import com.toeicspace.android.feature.exam.navigation.ExamEntry
import com.toeicspace.android.feature.main.presentation.MainRoute
import com.toeicspace.android.feature.studytools.navigation.StudyToolsEntry
import com.toeicspace.android.feature.vocabulary.domain.ReviewSource
import kotlinx.serialization.Serializable

/** The shell screen in the root graph. Its tabs live in a nested [MainGraph]. */
@Serializable
data object MainDestination

@Serializable
data object MainGraph

@Serializable
data object HomeTabRoute

@Serializable
data object ClassesTabRoute

@Serializable
data object PracticeTabRoute

@Serializable
data object VocabularyTabRoute

@Serializable
data object ProfileTabRoute

fun NavController.navigateToMain(navOptions: NavOptions? = null) =
    navigate(MainDestination, navOptions)

fun NavGraphBuilder.mainScreen(
    onNavigateToSignIn: () -> Unit,
    onNavigateToSignUp: () -> Unit,
    onNavigateToAccountInfo: () -> Unit,
    onNavigateToChangePassword: () -> Unit,
    onNavigateToCourseDetail: (courseId: String) -> Unit,
    onSessionEnded: () -> Unit,
    onNavigateToMyCourses: () -> Unit = {},
    onNavigateToMyClasses: () -> Unit = {},
    onNavigateToTeacherApplication: () -> Unit = {},
    onNavigateToVocabularySet: (setId: String) -> Unit = {},
    onNavigateToReview: (source: ReviewSource) -> Unit = {},
    onNavigateToRecall: () -> Unit = {},
    // --- Dictation (DICTATION) ---
    onNavigateToDictation: () -> Unit = {},
    onNavigateToDictationStage: (level: Int, stage: Int, courseId: Int) -> Unit = { _, _, _ -> },
    // --- Practice exam (EXAM) ---
    exam: ExamEntry = ExamEntry(),
    onNavigateToGrammar: () -> Unit = {},
    onNavigateToNews: () -> Unit = {},
    onNavigateToVideo: () -> Unit = {},
    onNavigateToLibrary: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToCourseList: () -> Unit = {},
    classes: ClassesTabEntry = ClassesTabEntry(),
    studyTools: StudyToolsEntry? = null,
) {
    composable<MainDestination> { entry ->
        val requestedTab by entry.savedStateHandle
            .getStateFlow<String?>(KEY_REQUESTED_TAB, null)
            .collectAsStateWithLifecycle()
        MainRoute(
            requestedTab = requestedTab?.toBottomNavTab(),
            onTabRequestHandled = { entry.savedStateHandle[KEY_REQUESTED_TAB] = null },
            exam = exam,
            onNavigateToVocabularySet = onNavigateToVocabularySet,
            onNavigateToReview = onNavigateToReview,
            onNavigateToRecall = onNavigateToRecall,
            onNavigateToDictation = onNavigateToDictation,
            onNavigateToDictationStage = onNavigateToDictationStage,
            onNavigateToGrammar = onNavigateToGrammar,
            onNavigateToSignIn = onNavigateToSignIn,
            onNavigateToSignUp = onNavigateToSignUp,
            onNavigateToAccountInfo = onNavigateToAccountInfo,
            onNavigateToChangePassword = onNavigateToChangePassword,
            onNavigateToCourseDetail = onNavigateToCourseDetail,
            onSessionEnded = onSessionEnded,
            onNavigateToMyCourses = onNavigateToMyCourses,
            onNavigateToMyClasses = onNavigateToMyClasses,
            onNavigateToTeacherApplication = onNavigateToTeacherApplication,
            onNavigateToNews = onNavigateToNews,
            onNavigateToVideo = onNavigateToVideo,
            onNavigateToLibrary = onNavigateToLibrary,
            onNavigateToNotifications = onNavigateToNotifications,
            onNavigateToCourseList = onNavigateToCourseList,
            classes = classes,
            studyTools = studyTools,
        )
    }
}

private const val KEY_REQUESTED_TAB = "requested_tab"

private fun String.toBottomNavTab(): BottomNavTab? =
    BottomNavTab.entries.firstOrNull { it.name == this }

/**
 * Leaves a full-screen page for the shell, opened on [tab]: "Về trang từ vựng" after a review lands
 * on the Vocabulary tab even when the review was started from Home.
 */
fun NavController.returnToMainTab(tab: BottomNavTab) {
    val main = runCatching { getBackStackEntry<MainDestination>() }.getOrNull()
    if (main == null) {
        popBackStack()
        return
    }
    main.savedStateHandle[KEY_REQUESTED_TAB] = tab.name
    popBackStack<MainDestination>(inclusive = false)
}

internal val BottomNavTab.route: Any
    get() =
        when (this) {
            BottomNavTab.HOME -> HomeTabRoute
            BottomNavTab.CLASSES -> ClassesTabRoute
            BottomNavTab.PRACTICE -> PracticeTabRoute
            BottomNavTab.VOCABULARY -> VocabularyTabRoute
            BottomNavTab.PROFILE -> ProfileTabRoute
        }

/** Everyone starts on Home; guests get their own version of it. */
internal val StartTab = BottomNavTab.HOME

internal fun NavDestination?.toTab(): BottomNavTab? =
    BottomNavTab.entries.firstOrNull { tab ->
        this?.hierarchy?.any { it.hasRoute(tab.route::class) } == true
    }

/**
 * Switches tab and keeps one entry per tab: each tab's state is saved and restored, and back goes
 * to the start tab before leaving the app.
 */
internal fun NavController.navigateToTab(tab: BottomNavTab) =
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

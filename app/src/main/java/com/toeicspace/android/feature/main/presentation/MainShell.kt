package com.toeicspace.android.feature.main.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.toeicspace.android.R
import com.toeicspace.android.core.analytics.TrackScreenViews
import com.toeicspace.android.core.ui.components.BottomNavBar
import com.toeicspace.android.core.ui.components.BottomNavTab
import com.toeicspace.android.core.ui.components.FloatingKey
import com.toeicspace.android.core.ui.components.ToeicNavigationRail
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.components.ToeicSnackbarHost
import com.toeicspace.android.core.ui.components.pageBackground
import com.toeicspace.android.core.ui.components.rememberComingSoonAction
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.classes.navigation.ClassesTabEntry
import com.toeicspace.android.feature.classes.presentation.tab.ClassesTab
import com.toeicspace.android.feature.exam.navigation.ExamEntry
import com.toeicspace.android.feature.home.presentation.HomeTab
import com.toeicspace.android.feature.main.navigation.ClassesTabRoute
import com.toeicspace.android.feature.main.navigation.HomeTabRoute
import com.toeicspace.android.feature.main.navigation.MainGraph
import com.toeicspace.android.feature.main.navigation.PracticeTabRoute
import com.toeicspace.android.feature.main.navigation.ProfileTabRoute
import com.toeicspace.android.feature.main.navigation.StartTab
import com.toeicspace.android.feature.main.navigation.VocabularyTabRoute
import com.toeicspace.android.feature.main.navigation.navigateToTab
import com.toeicspace.android.feature.main.navigation.route
import com.toeicspace.android.feature.main.navigation.toTab
import com.toeicspace.android.feature.notification.presentation.NotificationBadgeViewModel
import com.toeicspace.android.feature.practice.presentation.GameActions
import com.toeicspace.android.feature.practice.presentation.PracticeTab
import com.toeicspace.android.feature.profile.presentation.ProfileTab
import com.toeicspace.android.feature.studytools.navigation.StudyToolsEntry
import com.toeicspace.android.feature.vocabulary.domain.ReviewSource
import com.toeicspace.android.feature.vocabulary.presentation.home.VocabularyTab
import com.toeicspace.android.feature.vocabulary.presentation.library.LibraryEntryCard
import com.toeicspace.android.feature.vocabulary.presentation.review.ReviewDueCard

private const val RAIL_SCRIM_ALPHA = 0.32f

@Composable
internal fun MainRoute(
    onNavigateToSignIn: () -> Unit,
    onNavigateToSignUp: () -> Unit,
    onNavigateToAccountInfo: () -> Unit,
    onNavigateToChangePassword: () -> Unit,
    onNavigateToCourseDetail: (courseId: String) -> Unit,
    onSessionEnded: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToMyCourses: () -> Unit = {},
    onNavigateToMyClasses: () -> Unit = {},
    onNavigateToTeacherApplication: () -> Unit = {},
    onNavigateToVocabularySet: (setId: String) -> Unit = {},
    onNavigateToReview: (source: ReviewSource) -> Unit = {},
    onNavigateToRecall: () -> Unit = {},
    // --- Dictation (DICTATION) ---
    onNavigateToDictation: () -> Unit = {},
    onNavigateToDictationStage: (level: Int, stage: Int, courseId: Int) -> Unit = { _, _, _ -> },
    requestedTab: BottomNavTab? = null,
    onTabRequestHandled: () -> Unit = {},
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
    viewModel: MainViewModel = hiltViewModel(),
    badgeViewModel: NotificationBadgeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val unreadCount by badgeViewModel.unreadCount.collectAsStateWithLifecycle()
    LifecycleResumeEffect(badgeViewModel) {
        badgeViewModel.onResume()
        viewModel.onResume()
        onPauseOrDispose { }
    }

    LaunchedEffect(uiState) {
        if (uiState == MainUiState.SessionEnded) onSessionEnded()
    }

    when (val state = uiState) {
        is MainUiState.Ready ->
            MainShell(
                state = state,
                onSignInClick = onNavigateToSignIn,
                onSignUpClick = onNavigateToSignUp,
                onSignOutClick = viewModel::onSignOutClick,
                onAccountInfoClick = onNavigateToAccountInfo,
                onChangePasswordClick = onNavigateToChangePassword,
                onCourseClick = onNavigateToCourseDetail,
                onMyCoursesClick = onNavigateToMyCourses,
                onMyClassesClick = onNavigateToMyClasses,
                onTeacherApplicationClick = onNavigateToTeacherApplication,
                onVocabularySetClick = onNavigateToVocabularySet,
                onStartReview = onNavigateToReview,
                onStartRecall = onNavigateToRecall,
                onDictationClick = onNavigateToDictation,
                onDictationStageClick = onNavigateToDictationStage,
                requestedTab = requestedTab,
                onTabRequestHandled = onTabRequestHandled,
                exam = exam,
                onGrammarClick = onNavigateToGrammar,
                modifier = modifier,
                onNewsClick = onNavigateToNews,
                onVideoClick = onNavigateToVideo,
                onLibraryClick = onNavigateToLibrary,
                onNotificationsClick = onNavigateToNotifications,
                onCourseListClick = onNavigateToCourseList,
                classes = classes,
                studyTools = studyTools,
                unreadCount = unreadCount,
                onThemeToggle = viewModel::onThemeToggle,
            )
        // The session is read from local storage, so this lasts a frame or two.
        else -> Box(modifier = modifier.fillMaxSize().pageBackground())
    }
}

/**
 * The navigation stays put while the tabs swap beside it; each tab draws its own header with
 * [MainTabPage] and keeps its own state through [navigateToTab].
 */
@Composable
internal fun MainShell(
    state: MainUiState.Ready,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onAccountInfoClick: () -> Unit,
    onChangePasswordClick: () -> Unit,
    onCourseClick: (courseId: String) -> Unit,
    modifier: Modifier = Modifier,
    onMyCoursesClick: () -> Unit = {},
    onMyClassesClick: () -> Unit = {},
    onTeacherApplicationClick: () -> Unit = {},
    onVocabularySetClick: (setId: String) -> Unit = {},
    onStartReview: (source: ReviewSource) -> Unit = {},
    onStartRecall: () -> Unit = {},
    // --- Dictation (DICTATION) ---
    onDictationClick: () -> Unit = {},
    onDictationStageClick: (level: Int, stage: Int, courseId: Int) -> Unit = { _, _, _ -> },
    requestedTab: BottomNavTab? = null,
    onTabRequestHandled: () -> Unit = {},
    // --- Practice exam (EXAM) ---
    exam: ExamEntry = ExamEntry(),
    onGrammarClick: () -> Unit = {},
    onNewsClick: () -> Unit = {},
    onVideoClick: () -> Unit = {},
    onLibraryClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onCourseListClick: () -> Unit = {},
    classes: ClassesTabEntry = ClassesTabEntry(),
    studyTools: StudyToolsEntry? = null,
    unreadCount: Int = 0,
    onThemeToggle: (isDark: Boolean) -> Unit = {},
    navController: NavHostController = rememberNavController(),
) {
    // The tabs have their own nav controller, so their screen views are logged here.
    TrackScreenViews(navController)
    val viewer = state.viewer
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentTab = backStackEntry?.destination.toTab() ?: StartTab
    val onTabSelected: (BottomNavTab) -> Unit = { tab ->
        if (tab != currentTab) navController.navigateToTab(tab)
    }
    // A page above the shell asked to come back on a given tab.
    LaunchedEffect(requestedTab) {
        val tab = requestedTab ?: return@LaunchedEffect
        onTabSelected(tab)
        onTabRequestHandled()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val onComingSoon = rememberComingSoonAction(snackbarHostState)

    val windowWidth = currentWindowWidth()
    val useRail = windowWidth.isAtLeastMedium
    var railExpanded by rememberSaveable { mutableStateOf(false) }
    // The expanded rail always opens over the content, with a scrim, like a drawer: the page keeps
    // its layout instead of being squeezed sideways.
    val showRailOverlay = useRail && railExpanded
    BackHandler(enabled = showRailOverlay) { railExpanded = false }

    val rail: @Composable (expanded: Boolean) -> Unit = { expanded ->
        ToeicNavigationRail(
            selectedTab = currentTab,
            onTabSelected = { tab ->
                railExpanded = false
                onTabSelected(tab)
            },
            expanded = expanded,
            onMenuClick = { railExpanded = !railExpanded },
            account = { isExpanded ->
                RailAccount(
                    viewer = viewer,
                    isSelected = currentTab == BottomNavTab.PROFILE,
                    expanded = isExpanded,
                    onClick = {
                        railExpanded = false
                        onTabSelected(BottomNavTab.PROFILE)
                    },
                )
            },
        )
    }

    Scaffold(
        modifier = modifier.pageBackground(),
        containerColor = Color.Transparent,
        // The tabs draw their scene behind the status bar and pad their own header.
        contentWindowInsets =
            WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
        bottomBar = {
            if (!useRail) {
                BottomNavBar(
                    selectedTab = currentTab,
                    onTabSelected = onTabSelected,
                    modifier = Modifier.navigationBarsPadding(),
                    isGuest = viewer is Viewer.Guest,
                    avatarUrl = (viewer as? Viewer.Member)?.avatarUrl,
                )
            }
        },
        snackbarHost = { ToeicSnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        // The rail runs from edge to edge, behind the system bars (it pads its own items), so it
        // reads as part of the screen, not a floating card.
        Box(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) rail(false)
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(
                                start =
                                    if (useRail) {
                                        0.dp
                                    } else {
                                        innerPadding.calculateStartPadding(
                                            layoutDirection,
                                        )
                                    },
                                end = innerPadding.calculateEndPadding(layoutDirection),
                                bottom = innerPadding.calculateBottomPadding(),
                            ).consumeWindowInsets(innerPadding),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    MainTabsNavHost(
                        navController = navController,
                        chrome =
                            MainTabChrome(
                                viewer = viewer,
                                timeOfDay = state.timeOfDay,
                                homeScene = state.homeScene,
                                unreadCount = unreadCount,
                                onNotificationsClick = onNotificationsClick,
                                onThemeToggle = onThemeToggle,
                                onSignInClick = onSignInClick,
                                onSignUpClick = onSignUpClick,
                                onAvatarClick = { onTabSelected(BottomNavTab.PROFILE) },
                                studyTools = studyTools,
                            ),
                        onTabSelected = onTabSelected,
                        onAccountInfoClick = onAccountInfoClick,
                        onChangePasswordClick = onChangePasswordClick,
                        onCourseClick = onCourseClick,
                        onMyCoursesClick = onMyCoursesClick,
                        onMyClassesClick = onMyClassesClick,
                        onTeacherApplicationClick = onTeacherApplicationClick,
                        onVocabularySetClick = onVocabularySetClick,
                        onStartReview = onStartReview,
                        onStartRecall = onStartRecall,
                        onDictationClick = onDictationClick,
                        onDictationStageClick = onDictationStageClick,
                        exam = exam,
                        onGrammarClick = onGrammarClick,
                        onSignOutClick = onSignOutClick,
                        onComingSoon = onComingSoon,
                        snackbarHostState = snackbarHostState,
                        modifier = Modifier.fillMaxSize(),
                        onNewsClick = onNewsClick,
                        onVideoClick = onVideoClick,
                        onLibraryClick = onLibraryClick,
                        onCourseListClick = onCourseListClick,
                        classes = classes,
                    )
                    // "Sổ từ của tôi", which asks a guest to sign in; the headers have no room.
                    FloatingKey(
                        onClick = onLibraryClick,
                        contentDescription = stringResource(R.string.library_title),
                        modifier = Modifier.statusBarsPadding(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_book_marked),
                            contentDescription = null,
                        )
                    }
                }
            }
            if (showRailOverlay) {
                // Tapping outside, like Back, folds the rail again.
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(
                                MaterialTheme.colorScheme.scrim.copy(alpha = RAIL_SCRIM_ALPHA),
                            ).clickable(
                                interactionSource = null,
                                indication = null,
                                onClick = { railExpanded = false },
                            ),
                )
                rail(true)
            }
        }
    }
}

/** One destination per tab inside the nested [MainGraph]. Guests can open every tab. */
@Composable
private fun MainTabsNavHost(
    navController: NavHostController,
    chrome: MainTabChrome,
    onTabSelected: (BottomNavTab) -> Unit,
    onAccountInfoClick: () -> Unit,
    onChangePasswordClick: () -> Unit,
    onCourseClick: (courseId: String) -> Unit,
    onMyCoursesClick: () -> Unit,
    onMyClassesClick: () -> Unit,
    onTeacherApplicationClick: () -> Unit,
    onVocabularySetClick: (setId: String) -> Unit,
    onStartReview: (source: ReviewSource) -> Unit,
    onStartRecall: () -> Unit,
    onDictationClick: () -> Unit,
    onDictationStageClick: (level: Int, stage: Int, courseId: Int) -> Unit,
    exam: ExamEntry,
    onGrammarClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onComingSoon: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    onNewsClick: () -> Unit = {},
    onVideoClick: () -> Unit = {},
    onLibraryClick: () -> Unit = {},
    onCourseListClick: () -> Unit = {},
    classes: ClassesTabEntry = ClassesTabEntry(),
) {
    val games =
        GameActions(
            onDictationClick = onDictationClick,
            onDictationStageClick = onDictationStageClick,
            onVocabularyClick = { onTabSelected(BottomNavTab.VOCABULARY) },
            onExamClick = exam.onHomeClick,
            onGrammarClick = onGrammarClick,
            onNewsClick = onNewsClick,
            onVideoClick = onVideoClick,
        )
    NavHost(
        navController = navController,
        startDestination = StartTab.route,
        route = MainGraph::class,
        modifier = modifier,
    ) {
        composable<HomeTabRoute> {
            HomeTab(
                chrome = chrome,
                games = games,
                onCourseClick = onCourseClick,
                onCourseListClick = onCourseListClick,
                onStartReview = { onStartReview(ReviewSource.DUE) },
                onClassClick = classes.onClassClick,
            )
        }
        composable<VocabularyTabRoute> {
            MainTabPage(
                chrome = chrome,
                scene = ToeicScene.WATCHTOWER,
                title = stringResource(R.string.vocab_title_tab),
                fillWidth = true,
            ) {
                VocabularyTab(
                    onSetClick = onVocabularySetClick,
                    header = { windowWidth ->
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
                            ReviewDueCard(
                                windowWidth = windowWidth,
                                onStartReview = onStartReview,
                                onStartRecall = onStartRecall,
                                onSignInClick = chrome.onSignInClick,
                                onSignUpClick = chrome.onSignUpClick,
                            )
                            LibraryEntryCard(onClick = onLibraryClick)
                        }
                    },
                )
            }
        }
        composable<PracticeTabRoute> { PracticeTab(chrome = chrome, games = games) }
        composable<ClassesTabRoute> {
            ClassesTab(
                chrome = chrome,
                entry = classes,
                onCourseClick = onCourseClick,
                onMyCoursesClick = onMyCoursesClick,
                onCourseListClick = onCourseListClick,
            )
        }
        composable<ProfileTabRoute> {
            MainTabPage(
                chrome = chrome,
                scene = ToeicScene.IGLOO,
                title = stringResource(R.string.profile_title_tab),
                note =
                    if (chrome.viewer is Viewer.Guest) {
                        stringResource(R.string.profile_note_guest)
                    } else {
                        null
                    },
            ) {
                ProfileTab(
                    viewer = chrome.viewer,
                    onSignUpClick = chrome.onSignUpClick,
                    onSignInClick = chrome.onSignInClick,
                    onAccountInfoClick = onAccountInfoClick,
                    onChangePasswordClick = onChangePasswordClick,
                    onComingSoon = onComingSoon,
                    onSignOutClick = onSignOutClick,
                    snackbarHostState = snackbarHostState,
                    onMyCoursesClick = onMyCoursesClick,
                    onMyClassesClick = onMyClassesClick,
                    onTeacherApplicationClick = onTeacherApplicationClick,
                )
            }
        }
    }
}

package com.toeicspace.android.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navOptions
import com.toeicspace.android.core.ui.components.BottomNavTab
import com.toeicspace.android.feature.auth.navigation.SignInDestination
import com.toeicspace.android.feature.auth.navigation.authScreens
import com.toeicspace.android.feature.auth.navigation.changePasswordScreen
import com.toeicspace.android.feature.auth.navigation.navigateToChangePassword
import com.toeicspace.android.feature.auth.navigation.navigateToSignIn
import com.toeicspace.android.feature.auth.navigation.navigateToSignUp
import com.toeicspace.android.feature.checkout.navigation.checkoutScreen
import com.toeicspace.android.feature.checkout.navigation.navigateToCheckout
import com.toeicspace.android.feature.classes.navigation.classesTabEntry
import com.toeicspace.android.feature.classes.navigation.myClassesScreens
import com.toeicspace.android.feature.classes.navigation.navigateToAssignment
import com.toeicspace.android.feature.classes.navigation.navigateToClassAssignments
import com.toeicspace.android.feature.classes.navigation.navigateToClassMaterials
import com.toeicspace.android.feature.classes.navigation.navigateToClassPosts
import com.toeicspace.android.feature.classes.navigation.navigateToClassResults
import com.toeicspace.android.feature.classes.navigation.navigateToMaterial
import com.toeicspace.android.feature.classes.navigation.navigateToMyClassDetail
import com.toeicspace.android.feature.classes.navigation.navigateToMyClasses
import com.toeicspace.android.feature.classes.navigation.navigateToPost
import com.toeicspace.android.feature.classes.navigation.navigateToPostEditor
import com.toeicspace.android.feature.classes.navigation.navigateToStudyOverview
import com.toeicspace.android.feature.course.navigation.courseDetailScreen
import com.toeicspace.android.feature.course.navigation.courseListScreen
import com.toeicspace.android.feature.course.navigation.navigateBackToCourseList
import com.toeicspace.android.feature.course.navigation.navigateToCourseDetail
import com.toeicspace.android.feature.course.navigation.navigateToCourseList
import com.toeicspace.android.feature.course.navigation.navigateToRelatedCourse
import com.toeicspace.android.feature.course.navigation.returnToCourseAfterSignIn
import com.toeicspace.android.feature.dictation.navigation.dictationScreens
import com.toeicspace.android.feature.dictation.navigation.navigateToDictation
import com.toeicspace.android.feature.dictation.navigation.navigateToDictationStage
import com.toeicspace.android.feature.dictation.navigation.returnToDictationStageAfterSignIn
import com.toeicspace.android.feature.enrollment.navigation.myCoursesScreen
import com.toeicspace.android.feature.enrollment.navigation.navigateToMyCourses
import com.toeicspace.android.feature.exam.navigation.examEntry
import com.toeicspace.android.feature.exam.navigation.examScreens
import com.toeicspace.android.feature.exam.navigation.navigateToExamPlayer
import com.toeicspace.android.feature.exam.navigation.navigateToExamResult
import com.toeicspace.android.feature.grammar.navigation.grammarScreens
import com.toeicspace.android.feature.grammar.navigation.navigateToGrammarComments
import com.toeicspace.android.feature.grammar.navigation.navigateToGrammarMistakes
import com.toeicspace.android.feature.grammar.navigation.navigateToGrammarQuiz
import com.toeicspace.android.feature.grammar.navigation.navigateToGrammarRoadmap
import com.toeicspace.android.feature.grammar.navigation.navigateToGrammarTopic
import com.toeicspace.android.feature.grammar.navigation.navigateToNextGrammarTopic
import com.toeicspace.android.feature.grammar.navigation.returnToGrammarTopicAfterSignIn
import com.toeicspace.android.feature.lesson.navigation.lessonScreen
import com.toeicspace.android.feature.lesson.navigation.navigateToLesson
import com.toeicspace.android.feature.main.navigation.mainScreen
import com.toeicspace.android.feature.main.navigation.navigateToMain
import com.toeicspace.android.feature.main.navigation.returnToMainTab
import com.toeicspace.android.feature.news.navigation.navigateToNewsArticle
import com.toeicspace.android.feature.news.navigation.navigateToNewsDictation
import com.toeicspace.android.feature.news.navigation.navigateToNewsList
import com.toeicspace.android.feature.news.navigation.newsScreens
import com.toeicspace.android.feature.news.navigation.returnToNewsArticleAfterSignIn
import com.toeicspace.android.feature.notification.domain.NotificationTarget
import com.toeicspace.android.feature.notification.navigation.navigateToNotifications
import com.toeicspace.android.feature.notification.navigation.notificationsScreen
import com.toeicspace.android.feature.onboarding.navigation.OnboardingDestination
import com.toeicspace.android.feature.onboarding.navigation.navigateToOnboarding
import com.toeicspace.android.feature.onboarding.navigation.onboardingScreen
import com.toeicspace.android.feature.profile.navigation.accountInfoScreen
import com.toeicspace.android.feature.profile.navigation.navigateToAccountInfo
import com.toeicspace.android.feature.profile.navigation.navigateToTeacherApplication
import com.toeicspace.android.feature.profile.navigation.teacherApplicationScreen
import com.toeicspace.android.feature.splash.navigation.SplashDestination
import com.toeicspace.android.feature.splash.navigation.splashScreen
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.navigation.studyToolsEntry
import com.toeicspace.android.feature.studytools.navigation.studyToolsScreens
import com.toeicspace.android.feature.video.navigation.navigateToLearningPath
import com.toeicspace.android.feature.video.navigation.navigateToMyVideos
import com.toeicspace.android.feature.video.navigation.navigateToVideoCatalog
import com.toeicspace.android.feature.video.navigation.navigateToVideoWatch
import com.toeicspace.android.feature.video.navigation.videoScreens
import com.toeicspace.android.feature.vocabulary.domain.ReviewSource
import com.toeicspace.android.feature.vocabulary.navigation.libraryScreens
import com.toeicspace.android.feature.vocabulary.navigation.navigateToAddWord
import com.toeicspace.android.feature.vocabulary.navigation.navigateToFlashcards
import com.toeicspace.android.feature.vocabulary.navigation.navigateToLibrary
import com.toeicspace.android.feature.vocabulary.navigation.navigateToReviewSession
import com.toeicspace.android.feature.vocabulary.navigation.navigateToVocabularySet
import com.toeicspace.android.feature.vocabulary.navigation.navigateToWordImport
import com.toeicspace.android.feature.vocabulary.navigation.replaceVocabularySet
import com.toeicspace.android.feature.vocabulary.navigation.returnToLibrary
import com.toeicspace.android.feature.vocabulary.navigation.returnToVocabularySetAfterSignIn
import com.toeicspace.android.feature.vocabulary.navigation.reviewSessionScreen
import com.toeicspace.android.feature.vocabulary.navigation.vocabularyScreens

internal fun NavController.openNotificationTarget(target: NotificationTarget) =
    when (target) {
        NotificationTarget.MyClasses -> navigateToMyClasses()
        is NotificationTarget.ClassDetail -> navigateToMyClassDetail(target.classId)
        is NotificationTarget.ClassAssignments -> navigateToClassAssignments(target.classId)
        is NotificationTarget.Assignment ->
            navigateToAssignment(target.classId, target.assignmentId)
        is NotificationTarget.ClassPost -> navigateToPost(target.classId, target.postId)
        is NotificationTarget.ClassMaterials -> navigateToClassMaterials(target.classId)
        is NotificationTarget.Material -> navigateToMaterial(target.materialId)
        is NotificationTarget.ClassResults -> navigateToClassResults(target.classId)
        is NotificationTarget.ExamResult -> navigateToExamResult(target.attemptId)
        is NotificationTarget.Course -> navigateToCourseDetail(target.courseId)
        NotificationTarget.MyCourses -> navigateToMyCourses()
        NotificationTarget.Account -> navigateToAccountInfo()
    }

/**
 * Root navigation graph: Splash → Onboarding → Auth / Main shell (tabs) → Account info, Change
 * password, Course list, Course detail, Checkout, My courses, Lesson, My classes, Vocabulary set, flashcards,
 * review session, the dictation game, practice exams (test, practice set, exam paper, result)
 * and the grammar roadmap (roadmap, topic, quiz, mistake book), study reminders and the
 * study timer.
 * [onOpenStudyContent] opens the lesson a timer was set for.
 */
@Composable
fun ToeicSpaceNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    onOpenStudyContent: (StudyContent) -> Unit = {},
) {
    // Splash and onboarding are one-time screens, so they are removed from the back stack
    // once the user leaves them. Back from the next screen then exits the app.
    val clearSplash =
        navOptions {
            popUpTo<SplashDestination> { inclusive = true }
            launchSingleTop = true
        }
    val clearOnboarding =
        navOptions {
            popUpTo<OnboardingDestination> { inclusive = true }
            launchSingleTop = true
        }

    // Entering the app, or losing the session, starts a fresh back stack. Built on demand because
    // the graph id is only known once the NavHost has set the graph.
    fun clearAll() =
        navOptions {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }

    NavHost(
        navController = navController,
        startDestination = SplashDestination,
        modifier = modifier,
    ) {
        splashScreen(
            onNavigateToOnboarding = { navController.navigateToOnboarding(clearSplash) },
            onNavigateToSignIn = { navController.navigateToSignIn(navOptions = clearSplash) },
            onNavigateToHome = { navController.navigateToMain(clearSplash) },
        )
        onboardingScreen(
            onNavigateToSignUp = { navController.navigateToSignUp(clearOnboarding) },
            onNavigateToSignIn = { navController.navigateToSignIn(navOptions = clearOnboarding) },
            onContinueAsGuest = { navController.navigateToMain(clearOnboarding) },
        )
        authScreens(
            navController = navController,
            // A guest who left a page to sign in goes back to it; anyone else starts fresh.
            onEnterApp = {
                if (
                    !navController.returnToCourseAfterSignIn() &&
                    !navController.returnToVocabularySetAfterSignIn() &&
                    !navController.returnToGrammarTopicAfterSignIn() &&
                    !navController.returnToNewsArticleAfterSignIn() &&
                    !navController.returnToDictationStageAfterSignIn()
                ) {
                    navController.navigateToMain(clearAll())
                }
            },
        )
        mainScreen(
            onNavigateToSignIn = { navController.navigateToSignIn() },
            onNavigateToSignUp = { navController.navigateToSignUp() },
            onNavigateToAccountInfo = { navController.navigateToAccountInfo() },
            onNavigateToChangePassword = { navController.navigateToChangePassword() },
            onNavigateToCourseDetail = { navController.navigateToCourseDetail(it) },
            onSessionEnded = { navController.navigateToSignIn(navOptions = clearAll()) },
            onNavigateToMyCourses = { navController.navigateToMyCourses() },
            onNavigateToMyClasses = { navController.navigateToMyClasses() },
            onNavigateToTeacherApplication = { navController.navigateToTeacherApplication() },
            onNavigateToVocabularySet = { navController.navigateToVocabularySet(it) },
            onNavigateToReview = { navController.navigateToReviewSession(it) },
            onNavigateToRecall = {
                navController.navigateToReviewSession(ReviewSource.DUE, isRecall = true)
            },
            onNavigateToDictation = { navController.navigateToDictation() },
            onNavigateToDictationStage = { level, stage, courseId ->
                navController.navigateToDictationStage(level, stage, courseId)
            },
            // --- Practice exam (EXAM) ---
            exam = navController.examEntry(),
            onNavigateToGrammar = { navController.navigateToGrammarRoadmap() },
            onNavigateToNews = { navController.navigateToNewsList() },
            onNavigateToVideo = { navController.navigateToVideoCatalog() },
            onNavigateToLibrary = { navController.navigateToLibrary() },
            onNavigateToNotifications = { navController.navigateToNotifications() },
            onNavigateToCourseList = { navController.navigateToCourseList() },
            classes = navController.classesTabEntry(),
            studyTools = navController.studyToolsEntry(),
        )
        courseListScreen(
            onBack = { navController.popBackStack() },
            onCourseClick = { navController.navigateToCourseDetail(it) },
        )
        notificationsScreen(
            onBack = { navController.popBackStack() },
            onOpenTarget = navController::openNotificationTarget,
        )
        accountInfoScreen(onBack = { navController.popBackStack() })
        teacherApplicationScreen(
            onBack = { navController.popBackStack() },
            onSessionEnded = { navController.navigateToSignIn(navOptions = clearAll()) },
        )
        vocabularyScreens(
            onBack = { navController.popBackStack() },
            onStudySet = {
                setId,
                startIndex,
                ->
                navController.navigateToFlashcards(setId, startIndex)
            },
            onOpenSet = { navController.replaceVocabularySet(it) },
            onSignUpClick = { navController.navigateToSignUp() },
            onSignInClick = { navController.navigateToSignIn() },
        )
        libraryScreens(
            onBack = { navController.popBackStack() },
            onAddWord = { navController.navigateToAddWord(it) },
            onImportWords = { navController.navigateToWordImport(it) },
            onImportDone = { navController.returnToLibrary() },
            onStartReview = { source, folderId ->
                navController.navigateToReviewSession(source, folderId)
            },
            onSignInClick = { navController.navigateToSignIn() },
            onSignUpClick = { navController.navigateToSignUp() },
        )
        reviewSessionScreen(
            onBack = { navController.popBackStack() },
            onBackToVocabulary = { navController.returnToMainTab(BottomNavTab.VOCABULARY) },
        )
        // --- Dictation (DICTATION) ---
        dictationScreens(
            onBack = { navController.popBackStack() },
            onSignInClick = { navController.navigateToSignIn() },
            onSignUpClick = { navController.navigateToSignUp() },
            onPlayStage = { level, stage, courseId, mode ->
                navController.navigateToDictationStage(level, stage, courseId, mode)
            },
        )
        // --- Practice exam (EXAM) ---
        examScreens(
            navController = navController,
            onSignInClick = { navController.navigateToSignIn() },
            onSignUpClick = { navController.navigateToSignUp() },
        )
        grammarScreens(
            onBack = { navController.popBackStack() },
            onOpenTopic = { topic, part -> navController.navigateToGrammarTopic(topic, part) },
            onOpenNextTopic = { navController.navigateToNextGrammarTopic(it) },
            onOpenQuiz = { navController.navigateToGrammarQuiz(it) },
            onOpenComments = { navController.navigateToGrammarComments(it) },
            onOpenMistakes = { navController.navigateToGrammarMistakes() },
            onSignInClick = { navController.navigateToSignIn() },
            onSignUpClick = { navController.navigateToSignUp() },
        )
        courseDetailScreen(
            onBack = { navController.popBackStack() },
            onSignInRequired = { navController.navigateToSignIn() },
            onOpenLesson = { courseId, lessonId, preview ->
                navController.navigateToLesson(courseId, lessonId, preview)
            },
            onOpenCheckout = { navController.navigateToCheckout(it) },
            onCourseClick = { navController.navigateToRelatedCourse(it) },
            onBrowseCourses = { navController.navigateBackToCourseList() },
        )
        // Paid: back to the course page, which re-checks the enrollment on resume and turns the
        // buy button into "Vào học".
        checkoutScreen(
            onBack = { navController.popBackStack() },
            onPaid = { navController.popBackStack() },
        )
        lessonScreen(onBack = { navController.popBackStack() })
        myCoursesScreen(
            onBack = { navController.popBackStack() },
            onCourseClick = { navController.navigateToCourseDetail(it) },
        )
        myClassesScreens(
            onBack = { navController.popBackStack() },
            onClassClick = { navController.navigateToMyClassDetail(it) },
            onPostsClick = { navController.navigateToClassPosts(it) },
            onPostClick = { classId, postId -> navController.navigateToPost(classId, postId) },
            onEditPost = { classId, postId ->
                navController.navigateToPostEditor(classId, postId)
            },
            onOverviewClick = { navController.navigateToStudyOverview() },
            onMaterialsClick = { navController.navigateToClassMaterials(it) },
            onResultsClick = { navController.navigateToClassResults(it) },
            onAssignmentsClick = { navController.navigateToClassAssignments(it) },
            onAssignmentClick = { classId, assignmentId ->
                navController.navigateToAssignment(classId, assignmentId)
            },
            onOpenAttempt = { navController.navigateToExamPlayer(it, forAssignment = true) },
        )
        // --- Study reminders and timer (STUDY TOOLS) ---
        studyToolsScreens(
            navController = navController,
            onOpenContent = onOpenStudyContent,
            onSignUpClick = { navController.navigateToSignUp() },
            onSignInClick = { navController.navigateToSignIn() },
        )
        // --- News reader (G-1) ---
        newsScreens(
            onBack = { navController.popBackStack() },
            onLibraryClick = { navController.navigateToLibrary() },
            onArticleClick = { navController.navigateToNewsArticle(it) },
            onDictationClick = { navController.navigateToNewsDictation(it) },
            onSignInClick = { navController.navigateToSignIn() },
            onSignUpClick = { navController.navigateToSignUp() },
        )
        // --- Bilingual video (VIDEO) ---
        videoScreens(
            onBack = { navController.popBackStack() },
            onVideoClick = { videoId, title -> navController.navigateToVideoWatch(videoId, title) },
            onMyVideosClick = { navController.navigateToMyVideos() },
            onPathClick = { navController.navigateToLearningPath() },
            onSignInClick = { navController.navigateToSignIn() },
            onSignUpClick = { navController.navigateToSignUp() },
        )
        changePasswordScreen(
            onBack = { navController.popBackStack() },
            onPasswordChanged = { email ->
                navController.navigateToSignIn(
                    destination = SignInDestination(email = email, showPasswordReset = true),
                    navOptions = clearAll(),
                )
            },
            onSessionEnded = { navController.navigateToSignIn(navOptions = clearAll()) },
        )
    }
}

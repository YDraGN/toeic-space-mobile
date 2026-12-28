package com.toeicspace.android.feature.classes.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navOptions
import androidx.navigation.toRoute
import com.toeicspace.android.feature.classes.presentation.assignment.AssignmentDetailRoute
import com.toeicspace.android.feature.classes.presentation.assignment.ClassAssignmentsRoute
import com.toeicspace.android.feature.classes.presentation.detail.MyClassDetailRoute
import com.toeicspace.android.feature.classes.presentation.list.MyClassesRoute
import com.toeicspace.android.feature.classes.presentation.material.ClassMaterialsRoute
import com.toeicspace.android.feature.classes.presentation.overview.StudyOverviewRoute
import com.toeicspace.android.feature.classes.presentation.posts.ClassPostsRoute
import com.toeicspace.android.feature.classes.presentation.posts.PostDetailRoute
import com.toeicspace.android.feature.classes.presentation.posts.PostEditorRoute
import com.toeicspace.android.feature.classes.presentation.result.ClassResultsRoute
import kotlinx.serialization.Serializable

/** The student's classes, full screen above the shell in the root graph. */
@Serializable
data object MyClassesDestination

/** Next sessions, open work and attendance over all classes. */
@Serializable
data object StudyOverviewDestination

@Serializable
data class MyClassDetailDestination(
    val classId: String,
) {
    companion object {
        /** The argument key, the property name above, for reading it from a SavedStateHandle. */
        const val ARG_CLASS_ID = "classId"
    }
}

/** The work given to one class. */
@Serializable
data class ClassAssignmentsDestination(
    val classId: String,
) {
    companion object {
        const val ARG_CLASS_ID = "classId"
    }
}

@Serializable
data class AssignmentDetailDestination(
    val classId: String,
    val assignmentId: String,
) {
    companion object {
        const val ARG_CLASS_ID = "classId"
        const val ARG_ASSIGNMENT_ID = "assignmentId"
    }
}

/** What is posted in one class. */
@Serializable
data class ClassPostsDestination(
    val classId: String,
) {
    companion object {
        const val ARG_CLASS_ID = "classId"
    }
}

@Serializable
data class PostDetailDestination(
    val classId: String,
    val postId: String,
) {
    companion object {
        const val ARG_CLASS_ID = "classId"
        const val ARG_POST_ID = "postId"
    }
}

/** Writes a new post, or changes [postId]. */
@Serializable
data class PostEditorDestination(
    val classId: String,
    val postId: String? = null,
) {
    companion object {
        const val ARG_CLASS_ID = "classId"
        const val ARG_POST_ID = "postId"
    }
}

/** The materials of one class: [classId], or the one that has [materialId]. */
@Serializable
data class ClassMaterialsDestination(
    val classId: String? = null,
    val materialId: String? = null,
) {
    companion object {
        const val ARG_CLASS_ID = "classId"
        const val ARG_MATERIAL_ID = "materialId"
    }
}

/** The student's own results in one class. */
@Serializable
data class ClassResultsDestination(
    val classId: String,
) {
    companion object {
        const val ARG_CLASS_ID = "classId"
    }
}

/** Tapping twice opens one copy, not a stack of them. */
private val SingleTop = navOptions { launchSingleTop = true }

/** Where the parts of the "Lớp học" tab lead, as one value for the shell to pass on. */
data class ClassesTabEntry(
    val onClassClick: (classId: String) -> Unit = {},
    val onAssignmentClick: (classId: String, assignmentId: String) -> Unit = { _, _ -> },
    val onAllClassesClick: () -> Unit = {},
    val onOverviewClick: () -> Unit = {},
)

fun NavController.classesTabEntry(): ClassesTabEntry =
    ClassesTabEntry(
        onClassClick = ::navigateToMyClassDetail,
        onAssignmentClick = ::navigateToAssignment,
        onAllClassesClick = ::navigateToMyClasses,
        onOverviewClick = ::navigateToStudyOverview,
    )

fun NavController.navigateToMyClasses() = navigate(MyClassesDestination, SingleTop)

fun NavController.navigateToStudyOverview() = navigate(StudyOverviewDestination, SingleTop)

fun NavController.navigateToMyClassDetail(classId: String) =
    navigate(MyClassDetailDestination(classId), SingleTop)

fun NavController.navigateToClassAssignments(classId: String) =
    navigate(ClassAssignmentsDestination(classId), SingleTop)

fun NavController.navigateToAssignment(
    classId: String,
    assignmentId: String,
) = navigate(AssignmentDetailDestination(classId, assignmentId), SingleTop)

fun NavController.navigateToClassPosts(classId: String) =
    navigate(ClassPostsDestination(classId), SingleTop)

fun NavController.navigateToPost(
    classId: String,
    postId: String,
) = navigate(PostDetailDestination(classId, postId), SingleTop)

fun NavController.navigateToPostEditor(
    classId: String,
    postId: String?,
) = navigate(PostEditorDestination(classId, postId), SingleTop)

fun NavController.navigateToClassMaterials(classId: String) =
    navigate(ClassMaterialsDestination(classId = classId), SingleTop)

/** For a notification, which does not say which class the material belongs to. */
fun NavController.navigateToMaterial(materialId: String) =
    navigate(ClassMaterialsDestination(materialId = materialId), SingleTop)

fun NavController.navigateToClassResults(classId: String) =
    navigate(ClassResultsDestination(classId), SingleTop)

fun NavGraphBuilder.myClassesScreens(
    onBack: () -> Unit,
    onClassClick: (classId: String) -> Unit,
    onOverviewClick: () -> Unit,
    onPostsClick: (classId: String) -> Unit,
    onPostClick: (classId: String, postId: String) -> Unit,
    onEditPost: (classId: String, postId: String?) -> Unit,
    onMaterialsClick: (classId: String) -> Unit,
    onResultsClick: (classId: String) -> Unit,
    onAssignmentsClick: (classId: String) -> Unit,
    onAssignmentClick: (classId: String, assignmentId: String) -> Unit,
    onOpenAttempt: (attemptId: String) -> Unit,
) {
    composable<MyClassesDestination> {
        MyClassesRoute(
            onBackClick = onBack,
            onClassClick = onClassClick,
            onOverviewClick = onOverviewClick,
        )
    }
    composable<StudyOverviewDestination> {
        StudyOverviewRoute(
            onBackClick = onBack,
            onClassClick = onClassClick,
            onAssignmentClick = onAssignmentClick,
        )
    }
    composable<MyClassDetailDestination> { entry ->
        val classId = entry.toRoute<MyClassDetailDestination>().classId
        MyClassDetailRoute(
            onBackClick = onBack,
            onPostsClick = { onPostsClick(classId) },
            onMaterialsClick = { onMaterialsClick(classId) },
            onResultsClick = { onResultsClick(classId) },
            onAssignmentsClick = { onAssignmentsClick(classId) },
        )
    }
    composable<ClassAssignmentsDestination> { entry ->
        val classId = entry.toRoute<ClassAssignmentsDestination>().classId
        ClassAssignmentsRoute(
            onBackClick = onBack,
            onAssignmentClick = { onAssignmentClick(classId, it) },
        )
    }
    composable<AssignmentDetailDestination> {
        AssignmentDetailRoute(onBackClick = onBack, onOpenAttempt = onOpenAttempt)
    }
    composable<ClassPostsDestination> { entry ->
        val classId = entry.toRoute<ClassPostsDestination>().classId
        ClassPostsRoute(
            onBackClick = onBack,
            onPostClick = { onPostClick(classId, it) },
            onWriteClick = { onEditPost(classId, null) },
            onAssignmentClick = { onAssignmentClick(classId, it) },
            onMaterialsClick = { onMaterialsClick(classId) },
        )
    }
    composable<PostDetailDestination> { entry ->
        val destination = entry.toRoute<PostDetailDestination>()
        PostDetailRoute(
            onBackClick = onBack,
            onEditClick = { onEditPost(destination.classId, destination.postId) },
            onAssignmentClick = { onAssignmentClick(destination.classId, it) },
            onMaterialsClick = { onMaterialsClick(destination.classId) },
        )
    }
    composable<PostEditorDestination> {
        PostEditorRoute(onClose = onBack)
    }
    composable<ClassMaterialsDestination> {
        ClassMaterialsRoute(onBackClick = onBack)
    }
    composable<ClassResultsDestination> { entry ->
        val classId = entry.toRoute<ClassResultsDestination>().classId
        ClassResultsRoute(
            onBackClick = onBack,
            onAssignmentClick = { onAssignmentClick(classId, it) },
        )
    }
}

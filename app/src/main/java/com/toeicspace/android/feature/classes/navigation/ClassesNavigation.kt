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
import kotlinx.serialization.Serializable

/** The student's classes, full screen above the shell in the root graph. */
@Serializable
data object MyClassesDestination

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

/** Tapping twice opens one copy, not a stack of them. */
private val SingleTop = navOptions { launchSingleTop = true }

fun NavController.navigateToMyClasses() = navigate(MyClassesDestination, SingleTop)

fun NavController.navigateToMyClassDetail(classId: String) =
    navigate(MyClassDetailDestination(classId), SingleTop)

fun NavController.navigateToClassAssignments(classId: String) =
    navigate(ClassAssignmentsDestination(classId), SingleTop)

fun NavController.navigateToAssignment(
    classId: String,
    assignmentId: String,
) = navigate(AssignmentDetailDestination(classId, assignmentId), SingleTop)

fun NavGraphBuilder.myClassesScreens(
    onBack: () -> Unit,
    onClassClick: (classId: String) -> Unit,
    onAssignmentsClick: (classId: String) -> Unit,
    onAssignmentClick: (classId: String, assignmentId: String) -> Unit,
    onOpenAttempt: (attemptId: String) -> Unit,
) {
    composable<MyClassesDestination> {
        MyClassesRoute(onBackClick = onBack, onClassClick = onClassClick)
    }
    composable<MyClassDetailDestination> { entry ->
        val classId = entry.toRoute<MyClassDetailDestination>().classId
        MyClassDetailRoute(
            onBackClick = onBack,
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
}

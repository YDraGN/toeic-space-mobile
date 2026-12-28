package com.toeicspace.android.feature.notification.domain

/** Where tapping a notification leads. */
sealed interface NotificationTarget {
    data object MyClasses : NotificationTarget

    data class ClassDetail(
        val classId: String,
    ) : NotificationTarget

    data class ClassAssignments(
        val classId: String,
    ) : NotificationTarget

    data class Assignment(
        val classId: String,
        val assignmentId: String,
    ) : NotificationTarget

    data class ClassPost(
        val classId: String,
        val postId: String,
    ) : NotificationTarget

    data class ClassMaterials(
        val classId: String,
    ) : NotificationTarget

    /** A material whose class the backend does not name. */
    data class Material(
        val materialId: String,
    ) : NotificationTarget

    data class ClassResults(
        val classId: String,
    ) : NotificationTarget

    data class ExamResult(
        val attemptId: String,
    ) : NotificationTarget

    data class Course(
        val courseId: String,
    ) : NotificationTarget

    data object MyCourses : NotificationTarget

    data object Account : NotificationTarget
}

private val ValidId = Regex("[\\w-]+")
private val ClassPath = Regex("/my-classes/([\\w-]+)(?:/assignments/([\\w-]+))?(?:\\?(.*))?")

/**
 * The backend sends either a path of the web app ([path]) or only the [type] with the id of what it
 * is about ([relatedId], a class for most class activity). A path the app does not know is ignored
 * rather than guessed at.
 */
internal fun notificationTarget(
    type: String,
    path: String?,
    relatedId: String?,
): NotificationTarget? {
    val id = relatedId?.takeIf(ValidId::matches)
    return path?.let(::classTarget)
        ?: when (type) {
            // No longer a member, so the class itself cannot be opened.
            "StudentWithdrawn" -> NotificationTarget.MyClasses
            "AssignmentPublished", "AssignmentOverdue", "AssignmentFeedbackPublished",
            "GradePublished", "GradeUnpublished",
            -> id?.let(NotificationTarget::ClassAssignments) ?: NotificationTarget.MyClasses
            "StudentEnrolled", "ClassEnrolled", "ClassTeacherChanged", "ClassStarted",
            "ClassCompleted", "ClassPaused", "ClassResumed", "ClassUpdated", "ScheduleChanged",
            -> id?.let(NotificationTarget::ClassDetail) ?: NotificationTarget.MyClasses
            // These name a session, a schedule or a post, not the class it belongs to.
            "ScheduleCreated", "SessionAdded", "SessionUpdated", "SessionCancelled", "MeetChanged",
            "InstantMeetingStarted", "InstantMeetingEnded", "AttendanceAbsent",
            "AttendanceAdjusted", "ClassPostCreated",
            "ClassPostReplyCreated",
            -> NotificationTarget.MyClasses
            "ClassroomMaterialAdded", "ClassroomMaterialPublished",
            -> id?.let(NotificationTarget::Material) ?: NotificationTarget.MyClasses
            "ExamAttemptScored" -> id?.let(NotificationTarget::ExamResult)
            "CourseEnrolled" ->
                id?.let(NotificationTarget::Course) ?: NotificationTarget.MyCourses
            // The first names an order, the second a lesson.
            "PaymentSucceeded", "MaterialPublished" -> NotificationTarget.MyCourses
            in AccountTypes -> NotificationTarget.Account
            else -> null
        }
}

/**
 * "/my-classes/{id}?assignmentId=…" or "/my-classes/{id}?postId=…". The post that announces an
 * assignment leads straight to the assignment, unless the news is a reply under it.
 */
private fun classTarget(path: String): NotificationTarget? {
    val (classId, assignmentInPath, query) =
        ClassPath.matchEntire(path)?.destructured
            ?: return null
    val params =
        query
            .split('&')
            .filter { '=' in it }
            .associate { it.substringBefore('=') to it.substringAfter('=') }
    val assignmentId =
        assignmentInPath.ifEmpty { null }
            ?: params["assignmentId"]
            ?: params["referenceId"]
                ?.takeIf { params["postType"] == "Assignment" && "replyId" !in params }
    val postId = params["postId"]
    return when {
        assignmentId != null && ValidId.matches(assignmentId) ->
            NotificationTarget.Assignment(classId, assignmentId)
        postId != null && ValidId.matches(postId) -> NotificationTarget.ClassPost(classId, postId)
        params["tab"] == "materials" -> NotificationTarget.ClassMaterials(classId)
        params["tab"] == "results" -> NotificationTarget.ClassResults(classId)
        else -> NotificationTarget.ClassDetail(classId)
    }
}

package com.toeicspace.android.feature.notification.domain

import java.time.Instant

/** What a notification is about; decides its icon. */
enum class NotificationTopic {
    ASSIGNMENT,
    GRADE,
    SCHEDULE,
    MEETING,
    MATERIAL,
    POST,
    CLASS,
    EXAM,
    COURSE,
    PAYMENT,
    ACCOUNT,
    OTHER,
}

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val topic: NotificationTopic,
    val createdAt: Instant?,
    val isRead: Boolean,
    /** The screen it opens, or null when the app has none for it. */
    val target: NotificationTarget?,
)

data class NotificationPage(
    val items: List<AppNotification>,
    val hasNextPage: Boolean,
)

internal fun notificationTopic(type: String): NotificationTopic =
    when {
        type.startsWith("Grade") || type == "AssignmentFeedbackPublished" -> NotificationTopic.GRADE
        type == "GrammarCommentReplied" || type.startsWith("ClassPost") -> NotificationTopic.POST
        type.startsWith("Assignment") -> NotificationTopic.ASSIGNMENT
        type.startsWith("InstantMeeting") || type == "MeetChanged" -> NotificationTopic.MEETING
        type.startsWith("Session") || type.startsWith("Schedule") -> NotificationTopic.SCHEDULE
        type.startsWith("ClassroomMaterial") || type == "MaterialPublished" ->
            NotificationTopic.MATERIAL
        type.startsWith("Attendance") -> NotificationTopic.SCHEDULE
        type.startsWith("Class") || type.startsWith("Student") || type.startsWith("Teacher") ->
            NotificationTopic.CLASS
        type == "ExamAttemptScored" -> NotificationTopic.EXAM
        type == "CourseEnrolled" -> NotificationTopic.COURSE
        type == "PaymentSucceeded" -> NotificationTopic.PAYMENT
        type in AccountTypes -> NotificationTopic.ACCOUNT
        else -> NotificationTopic.OTHER
    }

internal val AccountTypes =
    setOf(
        "ActiveAccountCreated",
        "AccountActivated",
        "AccountSuspended",
        "AccountUnlocked",
        "PasswordChanged",
        "RoleChanged",
    )

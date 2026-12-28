package com.toeicspace.android.feature.studytools.domain

/** What the phone lets the study tools do right now. */
data class StudyPermissions(
    /** Notifications of the app and of the tool's own channel are on. */
    val canNotify: Boolean,
    /** Always true before Android 12. */
    val canUseExactAlarms: Boolean,
)

/** A line on the tool's page about something that is off; the learner may ignore it. */
enum class PermissionNotice {
    /** Nothing can be shown or rung. */
    NOTIFICATIONS_OFF,

    /** Android may be late with the alarm. */
    MAY_BE_LATE,
}

/** Notifications matter first: an exact alarm nobody sees helps no one. */
fun StudyPermissions.notice(): PermissionNotice? =
    when {
        !canNotify -> PermissionNotice.NOTIFICATIONS_OFF
        !canUseExactAlarms -> PermissionNotice.MAY_BE_LATE
        else -> null
    }

/**
 * Whether to explain and ask for notifications as the learner saves a reminder or starts a timer.
 * Only the first time: after a refusal the [notice] on the page is the way back.
 */
fun StudyPermissions.shouldAskForNotifications(wasAsked: Boolean): Boolean = !canNotify && !wasAsked

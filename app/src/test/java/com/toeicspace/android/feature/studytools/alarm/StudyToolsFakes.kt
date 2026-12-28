package com.toeicspace.android.feature.studytools.alarm

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.model.AuthUser
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.feature.studytools.domain.Reminder
import com.toeicspace.android.feature.studytools.domain.StudyCatalog
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.domain.StudyCount
import com.toeicspace.android.feature.studytools.domain.StudyGroup
import com.toeicspace.android.feature.studytools.domain.StudyItem
import com.toeicspace.android.feature.studytools.domain.StudyKind
import com.toeicspace.android.feature.studytools.domain.StudyLessons
import com.toeicspace.android.feature.studytools.domain.StudyPermissions
import com.toeicspace.android.feature.studytools.domain.StudyTimer
import com.toeicspace.android.feature.studytools.domain.TimerPhase
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.time.Instant

class FakeStudyAlarms : StudyAlarms {
    var reminderCheck: Instant? = null
        private set
    var timerEnd: Long? = null
        private set

    override fun setReminderCheck(at: Instant?) {
        reminderCheck = at
    }

    override fun setTimerEnd(atElapsedMillis: Long?) {
        timerEnd = atElapsedMillis
    }
}

class FakeStudyNotifier : StudyNotifier {
    val shownReminders = mutableListOf<String>()
    val dismissedReminders = mutableListOf<String>()
    var timerPhase: TimerPhase? = null
        private set

    /** One entry per end shown: whether it rang. */
    val timerEnds = mutableListOf<Boolean>()

    override fun showReminder(
        reminder: Reminder,
        studyAt: Instant,
        now: Instant,
    ) {
        shownReminders += reminder.id
    }

    override fun dismissReminder(reminderId: String) {
        dismissedReminders += reminderId
    }

    override fun showTimer(timer: StudyTimer) {
        timerPhase = timer.phase
    }

    override fun showTimerEnd(
        timer: StudyTimer,
        isLoud: Boolean,
    ) {
        timerPhase = timer.phase
        timerEnds += isLoud
    }

    override fun dismissTimer() {
        timerPhase = null
    }
}

fun testUser(id: String) =
    AuthUser(id = id, email = "$id@example.com", fullName = id, role = UserRole.User)

class FakeStudyPermissionChecker(
    var permissions: StudyPermissions = StudyPermissions(true, canUseExactAlarms = true),
) : StudyPermissionChecker {
    override fun forReminders() = permissions

    override fun forTimer() = permissions
}

/** Answers with [next], and with the lessons of [groups] one group at a time. */
class FakeStudyCatalog : StudyCatalog {
    var next: StudyContent? = null

    /** Never answers, as on a hanging network. */
    var isStuck = false
    var groups: Map<String, List<StudyItem>> = emptyMap()
    var error: AppError? = null

    override fun counts(): Flow<Map<StudyKind, StudyCount>> = flowOf(emptyMap())

    override suspend fun lessons(
        kind: StudyKind,
        groupId: String?,
    ): AppResult<StudyLessons> {
        error?.let { return AppResult.Failure(it) }
        val selected = groupId ?: groups.keys.firstOrNull()
        return AppResult.Success(
            StudyLessons(
                groups = groups.keys.map { StudyGroup(it, order = it.toInt()) },
                selectedGroup = selected,
                items = groups[selected].orEmpty(),
            ),
        )
    }

    override suspend fun next(
        kind: StudyKind,
        group: String,
    ): StudyContent? = if (isStuck) awaitCancellation() else next
}

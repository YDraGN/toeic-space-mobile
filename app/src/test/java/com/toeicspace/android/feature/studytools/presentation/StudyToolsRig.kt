package com.toeicspace.android.feature.studytools.presentation

import com.toeicspace.android.core.database.OfflineOwner
import com.toeicspace.android.feature.studytools.alarm.FakeStudyAlarms
import com.toeicspace.android.feature.studytools.alarm.FakeStudyCatalog
import com.toeicspace.android.feature.studytools.alarm.FakeStudyNotifier
import com.toeicspace.android.feature.studytools.alarm.FakeStudyPermissionChecker
import com.toeicspace.android.feature.studytools.alarm.ReminderManager
import com.toeicspace.android.feature.studytools.alarm.StudyTimerController
import com.toeicspace.android.feature.studytools.alarm.testUser
import com.toeicspace.android.feature.studytools.data.StudyToolsStore
import com.toeicspace.android.feature.studytools.domain.DeviceTime
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.InMemoryPreferencesDataStore
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** The study tools with everything of Android replaced, at noon on Monday 28 December 2026. */
internal class StudyToolsRig {
    val zone: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
    var now: Instant = at("2026-12-28T12:00")
    val store = StudyToolsStore(InMemoryPreferencesDataStore())
    val session = FakeSessionRepository(user = testUser("an"))
    val owner = OfflineOwner(session)
    val alarms = FakeStudyAlarms()
    val notifier = FakeStudyNotifier()
    val permissions = FakeStudyPermissionChecker()
    val catalog = FakeStudyCatalog()

    val reminders =
        ReminderManager(
            store = store,
            owner = owner,
            alarms = alarms,
            notifier = notifier,
            clock = { now.toEpochMilli() },
            zones = { zone },
        )
    val timer =
        StudyTimerController(
            store = store,
            owner = owner,
            alarms = alarms,
            notifier = notifier,
            clock = { DeviceTime(now.toEpochMilli(), now.toEpochMilli(), bootCount = 1) },
        )

    fun at(text: String): Instant = LocalDateTime.parse(text).atZone(zone).toInstant()
}

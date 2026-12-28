package com.toeicspace.android.feature.studytools.alarm

import com.toeicspace.android.core.common.Clock
import com.toeicspace.android.core.database.GUEST_OWNER_ID
import com.toeicspace.android.core.database.OfflineOwner
import com.toeicspace.android.feature.studytools.data.StudyToolsStore
import com.toeicspace.android.feature.studytools.domain.Reminder
import com.toeicspace.android.feature.studytools.domain.ReminderSchedule
import com.toeicspace.android.feature.studytools.domain.checkReminders
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** The phone's time zone, read anew each time because it changes with a flight. */
fun interface ZoneProvider {
    fun current(): ZoneId
}

/**
 * The only way to change reminders: every change saves the list, shows what is due and moves the
 * one alarm to whatever rings next. Only the reminders of the account in use ring; a guest has
 * none and cannot make any.
 */
@Singleton
class ReminderManager
    @Inject
    constructor(
        private val store: StudyToolsStore,
        private val owner: OfflineOwner,
        private val alarms: StudyAlarms,
        private val notifier: StudyNotifier,
        private val clock: Clock,
        private val zones: ZoneProvider,
    ) {
        private val mutex = Mutex()

        /** Reminders need an account; the timer does not. */
        val isGuest: Flow<Boolean> = owner.id.map { it == GUEST_OWNER_ID }

        @OptIn(ExperimentalCoroutinesApi::class)
        val reminders: Flow<List<Reminder>> =
            owner.id.flatMapLatest { ownerId ->
                if (ownerId == GUEST_OWNER_ID) flowOf(emptyList()) else store.reminders(ownerId)
            }

        /** Runs for as long as the app does. */
        suspend fun followOwner() =
            owner.id.collect { ownerId ->
                store.remindersOfOthers(ownerId).forEach { notifier.dismissReminder(it.id) }
                sync()
            }

        /** Adds [reminder], or replaces the one with its id; either way it is on from now. */
        suspend fun save(reminder: Reminder) =
            update { reminders, now ->
                val saved =
                    reminder.copy(isEnabled = true, armedFrom = now.toEpochMilli(), snooze = null)
                if (reminders.any { it.id == saved.id }) {
                    notifier.dismissReminder(saved.id)
                    reminders.map { if (it.id == saved.id) saved else it }
                } else {
                    reminders + saved
                }
            }

        suspend fun setEnabled(
            reminderId: String,
            isEnabled: Boolean,
        ) = update { reminders, now ->
            if (!isEnabled) notifier.dismissReminder(reminderId)
            reminders.map { reminder ->
                when {
                    reminder.id != reminderId -> reminder
                    isEnabled -> ReminderSchedule.turnedOn(reminder, now, zones.current())
                    else -> reminder.copy(isEnabled = false, snooze = null)
                }
            }
        }

        suspend fun delete(reminderId: String) =
            update { reminders, _ ->
                notifier.dismissReminder(reminderId)
                reminders.filterNot { it.id == reminderId }
            }

        /** "Nhắc lại sau 10 phút" on the notification for studying at [studyAt]. */
        suspend fun snooze(
            reminderId: String,
            studyAt: Instant,
        ) = update { reminders, now ->
            notifier.dismissReminder(reminderId)
            reminders.map {
                if (it.id == reminderId) ReminderSchedule.snoozed(it, studyAt, now) else it
            }
        }

        /** After the alarm, a restart, a clock or time zone change, or a new exact-alarm setting. */
        suspend fun sync() = update { reminders, _ -> reminders }

        private suspend fun update(change: (List<Reminder>, Instant) -> List<Reminder>) =
            mutex.withLock {
                val ownerId = owner.currentId()
                if (ownerId == GUEST_OWNER_ID) {
                    alarms.setReminderCheck(null)
                    return@withLock
                }
                val before = store.reminders(ownerId).first()
                val now = Instant.ofEpochMilli(clock.nowMillis())
                val check = checkReminders(change(before, now), now, zones.current())
                // Saved before showing: a crash in between must not ring the same reminder twice.
                if (check.reminders != before) store.saveReminders(ownerId, check.reminders)
                check.due.forEach { (reminder, occurrence) ->
                    notifier.showReminder(reminder, occurrence.studyAt, now)
                }
                alarms.setReminderCheck(check.nextRing)
            }
    }

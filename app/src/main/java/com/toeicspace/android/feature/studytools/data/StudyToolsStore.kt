package com.toeicspace.android.feature.studytools.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.toeicspace.android.feature.studytools.domain.Reminder
import com.toeicspace.android.feature.studytools.domain.StudyTimer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** The file of the study tools (ADR 0008), apart from the preferences and the session. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class StudyToolsDataStore

/**
 * Reminders and the study timer, kept on this device only. Reminders are kept per account (and
 * for the guest), so they are back when that account signs in again.
 */
@Singleton
class StudyToolsStore
    @Inject
    constructor(
        @StudyToolsDataStore private val dataStore: DataStore<Preferences>,
    ) {
        // Its own, so that a change to how the backend's answers are read cannot lose reminders.
        private val json =
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            }
        private val reminderList = ListSerializer(Reminder.serializer())

        fun reminders(ownerId: String): Flow<List<Reminder>> =
            dataStore.data
                .map { it.read(remindersKey(ownerId), reminderList).orEmpty() }
                .distinctUntilChanged()

        suspend fun saveReminders(
            ownerId: String,
            reminders: List<Reminder>,
        ) {
            dataStore.edit {
                it[remindersKey(ownerId)] =
                    json.encodeToString(reminderList, reminders)
            }
        }

        /** Of every account but [ownerId] on this phone. */
        suspend fun remindersOfOthers(ownerId: String): List<Reminder> {
            val preferences = dataStore.data.first()
            return preferences
                .asMap()
                .keys
                .filter {
                    it.name.startsWith(REMINDERS_PREFIX) &&
                        it.name != remindersKey(ownerId).name
                }.flatMap {
                    preferences
                        .read(stringPreferencesKey(it.name), reminderList)
                        .orEmpty()
                }
        }

        suspend fun timer(): StudyTimer? =
            dataStore.data.first().read(TimerKey, StudyTimer.serializer())

        suspend fun saveTimer(timer: StudyTimer?) {
            dataStore.edit {
                if (timer == null) {
                    it.remove(TimerKey)
                } else {
                    it[TimerKey] = json.encodeToString(StudyTimer.serializer(), timer)
                }
            }
        }

        /** What the timer page starts from: the length and the switch as they were last used. */
        val timerDefaults: Flow<TimerDefaults> =
            dataStore.data
                .map {
                    TimerDefaults(
                        length = it[TimerLengthKey]?.milliseconds ?: StudyTimer.DefaultLength,
                        hasAlert = it[TimerAlertKey] ?: true,
                    )
                }.distinctUntilChanged()

        suspend fun saveTimerDefaults(defaults: TimerDefaults) {
            dataStore.edit {
                it[TimerLengthKey] = defaults.length.inWholeMilliseconds
                it[TimerAlertKey] = defaults.hasAlert
            }
        }

        /** Whether the study tools have explained and asked for notifications before. */
        suspend fun wasNotificationAsked(): Boolean =
            dataStore.data.first()[NotificationAskedKey] ?: false

        suspend fun setNotificationAsked() {
            dataStore.edit { it[NotificationAskedKey] = true }
        }

        /** Null when missing or unreadable, which only a broken file or a downgrade can cause. */
        private fun <T> Preferences.read(
            key: Preferences.Key<String>,
            serializer: KSerializer<T>,
        ): T? =
            this[key]?.let { text ->
                try {
                    json.decodeFromString(serializer, text)
                } catch (_: SerializationException) {
                    null
                }
            }

        private companion object {
            const val REMINDERS_PREFIX = "reminders_"
            val TimerKey = stringPreferencesKey("timer")
            val TimerLengthKey = longPreferencesKey("timer_length")
            val TimerAlertKey = booleanPreferencesKey("timer_alert")
            val NotificationAskedKey = booleanPreferencesKey("notification_asked")

            fun remindersKey(ownerId: String) = stringPreferencesKey(REMINDERS_PREFIX + ownerId)
        }
    }

data class TimerDefaults(
    val length: Duration = StudyTimer.DefaultLength,
    val hasAlert: Boolean = true,
)

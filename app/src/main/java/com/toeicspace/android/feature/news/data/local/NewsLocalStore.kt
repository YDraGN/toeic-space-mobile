package com.toeicspace.android.feature.news.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.toeicspace.android.feature.news.domain.GuestReading
import com.toeicspace.android.feature.news.domain.LocalReaderMode
import com.toeicspace.android.feature.news.domain.NewsDictationRecord
import com.toeicspace.android.feature.news.domain.NewsReadingMode
import com.toeicspace.android.feature.news.domain.ReaderLook
import com.toeicspace.android.feature.news.domain.ReaderStyle
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Qualifier

/** The news reader's own DataStore file, apart from the app preferences. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class NewsDataStore

/** What the news reader keeps on this device: guest progress and the chosen reader mode. */
interface NewsLocalStore {
    suspend fun guestReadings(): Map<String, GuestReading>

    suspend fun saveGuestReading(reading: GuestReading)

    suspend fun removeGuestReadings(slugs: Collection<String>)

    suspend fun readerMode(): LocalReaderMode?

    suspend fun saveReaderMode(mode: LocalReaderMode)
}

@Serializable
private data class StoredGuestReading(
    val seconds: Int = 0,
    val completed: Boolean = false,
    val updatedAt: Long = 0,
    val dictation: Map<String, StoredDictation> = emptyMap(),
)

/** Without the grade: it is only needed right after a check. */
@Serializable
private data class StoredDictation(
    val passed: Boolean = false,
    val unaided: Boolean = false,
    val revealed: Boolean = false,
    val attempts: Int = 0,
    val input: String? = null,
)

private fun StoredDictation.toDomain() =
    NewsDictationRecord(
        passed = passed,
        unaided = unaided,
        revealed = revealed,
        attempts = attempts,
        input = input,
    )

private fun NewsDictationRecord.toStored() =
    StoredDictation(
        passed = passed,
        unaided = unaided,
        revealed = revealed,
        attempts = attempts,
        input = input,
    )

private val KEY_GUEST_READINGS = stringPreferencesKey("news_guest_readings")
private val KEY_READER_MODE = stringPreferencesKey("news_reader_mode")
private val KEY_READER_STYLE = stringPreferencesKey("news_reader_style")
private val KEY_READER_DARK = booleanPreferencesKey("news_reader_dark")
private val KEY_READER_FONT_SIZE = intPreferencesKey("news_reader_font_size")
private val KEY_READER_MODE_UPDATED_AT = longPreferencesKey("news_reader_mode_updated_at")

/** Guest progress as one small JSON map (slug → progress); it is cleared once merged. */
internal class DataStoreNewsLocalStore
    @Inject
    constructor(
        @param:NewsDataStore private val dataStore: DataStore<Preferences>,
        private val json: Json,
    ) : NewsLocalStore {
        override suspend fun guestReadings(): Map<String, GuestReading> =
            decode(dataStore.data.first()[KEY_GUEST_READINGS])

        override suspend fun saveGuestReading(reading: GuestReading) {
            dataStore.edit { prefs ->
                val current = decode(prefs[KEY_GUEST_READINGS]).toMutableMap()
                current[reading.slug] = reading
                prefs[KEY_GUEST_READINGS] = encode(current)
            }
        }

        override suspend fun removeGuestReadings(slugs: Collection<String>) {
            dataStore.edit { prefs ->
                val current = decode(prefs[KEY_GUEST_READINGS]) - slugs.toSet()
                prefs[KEY_GUEST_READINGS] = encode(current)
            }
        }

        override suspend fun readerMode(): LocalReaderMode? {
            val prefs = dataStore.data.first()
            val mode = NewsReadingMode.fromName(prefs[KEY_READER_MODE]) ?: return null
            return LocalReaderMode(
                mode = mode,
                updatedAtMillis = prefs[KEY_READER_MODE_UPDATED_AT] ?: 0,
                look =
                    ReaderLook(
                        style =
                            ReaderStyle.entries.firstOrNull { it.name == prefs[KEY_READER_STYLE] }
                                ?: ReaderStyle.CLASSIC,
                        isDark = prefs[KEY_READER_DARK],
                        fontSize =
                            prefs[KEY_READER_FONT_SIZE] ?: ReaderLook.DEFAULT_FONT_SIZE,
                    ),
            )
        }

        override suspend fun saveReaderMode(mode: LocalReaderMode) {
            dataStore.edit { prefs ->
                prefs[KEY_READER_MODE] = mode.mode.name
                prefs[KEY_READER_MODE_UPDATED_AT] = mode.updatedAtMillis
                prefs[KEY_READER_STYLE] = mode.look.style.name
                prefs[KEY_READER_FONT_SIZE] = mode.look.fontSize
                when (val isDark = mode.look.isDark) {
                    null -> prefs.remove(KEY_READER_DARK)
                    else -> prefs[KEY_READER_DARK] = isDark
                }
            }
        }

        private fun decode(raw: String?): Map<String, GuestReading> {
            if (raw.isNullOrBlank()) return emptyMap()
            val stored =
                try {
                    json.decodeFromString<Map<String, StoredGuestReading>>(raw)
                } catch (_: SerializationException) {
                    emptyMap()
                } catch (_: IllegalArgumentException) {
                    emptyMap()
                }
            return stored.mapValues { (slug, value) ->
                GuestReading(
                    slug = slug,
                    readingSeconds = value.seconds,
                    completed = value.completed,
                    updatedAtMillis = value.updatedAt,
                    dictation = value.dictation.mapValues { (_, entry) -> entry.toDomain() },
                )
            }
        }

        private fun encode(readings: Map<String, GuestReading>): String =
            json.encodeToString(
                readings.mapValues { (_, value) ->
                    StoredGuestReading(
                        seconds = value.readingSeconds,
                        completed = value.completed,
                        updatedAt = value.updatedAtMillis,
                        dictation = value.dictation.mapValues { (_, record) -> record.toStored() },
                    )
                },
            )
    }

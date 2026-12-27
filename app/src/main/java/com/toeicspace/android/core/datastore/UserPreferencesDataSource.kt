package com.toeicspace.android.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.toeicspace.android.core.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("pref_onboarding_completed")
private val KEY_GUEST_MODE = booleanPreferencesKey("pref_guest_mode")
private val KEY_NOTIFICATIONS_ASKED = booleanPreferencesKey("pref_notifications_asked")
private val KEY_THEME = stringPreferencesKey("pref_theme")
private val KEY_REGISTERED_PUSH_TOKEN = stringPreferencesKey("pref_registered_push_token")

data class UserPreferences(
    val isOnboardingCompleted: Boolean,
    val isGuest: Boolean,
)

/** Local, non-sensitive user preferences backed by Preferences DataStore. */
@Singleton
class UserPreferencesDataSource
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) {
        val userPreferences: Flow<UserPreferences> =
            dataStore.data.map { prefs ->
                UserPreferences(
                    isOnboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
                    isGuest = prefs[KEY_GUEST_MODE] ?: false,
                )
            }

        val theme: Flow<ThemePreference> =
            dataStore.data.map { prefs ->
                ThemePreference.entries.find { it.name == prefs[KEY_THEME] }
                    ?: ThemePreference.LIGHT
            }

        /** Whether the learner has already been asked to turn notifications on. */
        val isNotificationsAsked: Flow<Boolean> =
            dataStore.data.map { prefs -> prefs[KEY_NOTIFICATIONS_ASKED] ?: false }

        suspend fun setNotificationsAsked() {
            dataStore.edit { prefs -> prefs[KEY_NOTIFICATIONS_ASKED] = true }
        }

        /** The FCM token the backend may hold for this device; null once it has been given up. */
        val registeredPushToken: Flow<String?> =
            dataStore.data.map { prefs -> prefs[KEY_REGISTERED_PUSH_TOKEN] }

        suspend fun setRegisteredPushToken(token: String?) {
            dataStore.edit { prefs ->
                if (token == null) {
                    prefs.remove(KEY_REGISTERED_PUSH_TOKEN)
                } else {
                    prefs[KEY_REGISTERED_PUSH_TOKEN] = token
                }
            }
        }

        suspend fun setTheme(theme: ThemePreference) {
            dataStore.edit { prefs -> prefs[KEY_THEME] = theme.name }
        }

        suspend fun setOnboardingCompleted(completed: Boolean) {
            dataStore.edit { prefs -> prefs[KEY_ONBOARDING_COMPLETED] = completed }
        }

        suspend fun setGuest(isGuest: Boolean) {
            dataStore.edit { prefs -> prefs[KEY_GUEST_MODE] = isGuest }
        }
    }

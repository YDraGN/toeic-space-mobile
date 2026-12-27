package com.toeicspace.android.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.toeicspace.android.core.model.ThemePreference
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class UserPreferencesDataSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.dataStore(): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(folder.root, "test.preferences_pb") },
        )

    @Test
    fun `the theme is light until the learner picks one`() =
        runTest {
            val source = UserPreferencesDataSource(dataStore())

            assertEquals(ThemePreference.LIGHT, source.theme.first())
        }

    @Test
    fun `the picked theme is kept and leaves the other preferences alone`() =
        runTest {
            val source = UserPreferencesDataSource(dataStore())

            source.setTheme(ThemePreference.SYSTEM)

            assertEquals(ThemePreference.SYSTEM, source.theme.first())
            assertFalse(source.userPreferences.first().isOnboardingCompleted)
        }

    @Test
    fun `a value this version does not know falls back to light`() =
        runTest {
            val dataStore = dataStore()
            dataStore.edit { it[stringPreferencesKey("pref_theme")] = "SEPIA" }

            assertEquals(ThemePreference.LIGHT, UserPreferencesDataSource(dataStore).theme.first())
        }
}

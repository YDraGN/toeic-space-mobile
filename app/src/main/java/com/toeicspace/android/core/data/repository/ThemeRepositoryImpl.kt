package com.toeicspace.android.core.data.repository

import com.toeicspace.android.core.datastore.UserPreferencesDataSource
import com.toeicspace.android.core.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

internal class ThemeRepositoryImpl
    @Inject
    constructor(
        private val userPreferencesDataSource: UserPreferencesDataSource,
    ) : ThemeRepository {
        override val theme: Flow<ThemePreference> =
            userPreferencesDataSource.theme.distinctUntilChanged()

        override suspend fun setTheme(theme: ThemePreference) {
            userPreferencesDataSource.setTheme(theme)
        }
    }

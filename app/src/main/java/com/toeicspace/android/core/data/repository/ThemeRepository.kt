package com.toeicspace.android.core.data.repository

import com.toeicspace.android.core.model.ThemePreference
import kotlinx.coroutines.flow.Flow

/** The learner's choice between the light and dark themes, kept on this device. */
interface ThemeRepository {
    val theme: Flow<ThemePreference>

    suspend fun setTheme(theme: ThemePreference)
}

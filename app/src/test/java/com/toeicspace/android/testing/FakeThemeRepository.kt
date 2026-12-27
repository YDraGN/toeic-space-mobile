package com.toeicspace.android.testing

import com.toeicspace.android.core.data.repository.ThemeRepository
import com.toeicspace.android.core.model.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow

class FakeThemeRepository : ThemeRepository {
    override val theme = MutableStateFlow(ThemePreference.LIGHT)

    override suspend fun setTheme(theme: ThemePreference) {
        this.theme.value = theme
    }
}

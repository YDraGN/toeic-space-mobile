package com.toeicspace.android.feature.main.presentation

import com.toeicspace.android.core.common.Clock
import com.toeicspace.android.core.model.ThemePreference
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.feature.profile.domain.UserProfile
import com.toeicspace.android.testing.FakeProfileRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.FakeThemeRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.TestUser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class MainViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = Clock { 0L }
    private val themes = FakeThemeRepository()

    @Test
    fun `signed-in user is a member with name and email`() =
        runTest {
            val viewModel =
                MainViewModel(
                    FakeSessionRepository(user = TestUser),
                    FakeProfileRepository(initial = null),
                    clock,
                    themes,
                )

            val state = viewModel.uiState.first { it is MainUiState.Ready } as MainUiState.Ready

            assertEquals(
                Viewer.Member(fullName = TestUser.fullName, email = TestUser.email),
                state.viewer,
            )
        }

    @Test
    fun `a member keeps the role that decides who may apply to teach`() =
        runTest {
            val viewModel =
                MainViewModel(
                    FakeSessionRepository(user = TestUser.copy(role = UserRole.Teacher)),
                    FakeProfileRepository(initial = null),
                    clock,
                    themes,
                )

            val state = viewModel.uiState.first { it is MainUiState.Ready } as MainUiState.Ready

            assertEquals(UserRole.Teacher, (state.viewer as Viewer.Member).role)
        }

    @Test
    fun `guest without an account is a guest viewer`() =
        runTest {
            val viewModel =
                MainViewModel(
                    FakeSessionRepository(isGuest = true),
                    FakeProfileRepository(initial = null),
                    clock,
                    themes,
                )

            val state = viewModel.uiState.first { it is MainUiState.Ready } as MainUiState.Ready

            assertEquals(Viewer.Guest, state.viewer)
        }

    @Test
    fun `the header key keeps the chosen look`() =
        runTest {
            val viewModel =
                MainViewModel(
                    FakeSessionRepository(isGuest = true),
                    FakeProfileRepository(initial = null),
                    clock,
                    themes,
                )

            viewModel.onThemeToggle(isDark = true)
            assertEquals(ThemePreference.DARK, themes.theme.value)

            viewModel.onThemeToggle(isDark = false)
            assertEquals(ThemePreference.LIGHT, themes.theme.value)
        }

    @Test
    fun `signing out ends the session`() =
        runTest {
            val repository = FakeSessionRepository(user = TestUser)
            val viewModel =
                MainViewModel(repository, FakeProfileRepository(initial = null), clock, themes)
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler),
            ) { viewModel.uiState.collect {} }

            viewModel.onSignOutClick()

            assertEquals(MainUiState.SessionEnded, viewModel.uiState.value)
            assertEquals(1, repository.signOutCount)
        }

    @Test
    fun `session expiring on the server ends the session`() =
        runTest {
            val repository = FakeSessionRepository(user = TestUser)
            val viewModel =
                MainViewModel(repository, FakeProfileRepository(initial = null), clock, themes)
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler),
            ) { viewModel.uiState.collect {} }
            assertTrue(viewModel.uiState.value is MainUiState.Ready)

            repository.expireSession()

            assertEquals(MainUiState.SessionEnded, viewModel.uiState.value)
        }

    @Test
    fun `the shell stays ready while a page above it is open`() =
        runTest {
            // Nothing collects the state while course detail covers the shell; it must not fall
            // back to Loading, or the shell would rebuild on the start tab when the learner returns.
            val viewModel =
                MainViewModel(
                    FakeSessionRepository(user = TestUser),
                    FakeProfileRepository(initial = null),
                    clock,
                    themes,
                )

            assertTrue(viewModel.uiState.value is MainUiState.Ready)
        }

    @Test
    fun `member shows the avatar from the fetched profile`() =
        runTest {
            val profiles =
                FakeProfileRepository(
                    UserProfile(
                        fullName = TestUser.fullName,
                        email = TestUser.email,
                        avatarUrl = "https://cdn.test/a.webp",
                    ),
                )
            val viewModel =
                MainViewModel(FakeSessionRepository(user = TestUser), profiles, clock, themes)

            val state = viewModel.uiState.first { it is MainUiState.Ready } as MainUiState.Ready

            assertEquals("https://cdn.test/a.webp", (state.viewer as Viewer.Member).avatarUrl)
            assertEquals(1, profiles.refreshCount)
        }

    @Test
    fun `coming back later in the day changes the greeting and the scene`() {
        var hour = 9
        val viewModel =
            MainViewModel(
                FakeSessionRepository(user = TestUser),
                FakeProfileRepository(initial = null),
                clock = {
                    LocalDate
                        .of(2026, 12, 27)
                        .atTime(hour, 0)
                        .atZone(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli()
                },
                themeRepository = themes,
            )
        val morning = viewModel.uiState.value as MainUiState.Ready
        assertEquals(TimeOfDay.MORNING, morning.timeOfDay)
        assertEquals(ToeicScene.LIGHTHOUSE_MORNING, morning.homeScene)

        hour = 20
        viewModel.onResume()

        val evening = viewModel.uiState.value as MainUiState.Ready
        assertEquals(TimeOfDay.EVENING, evening.timeOfDay)
        assertEquals(ToeicScene.LIGHTHOUSE_NIGHT, evening.homeScene)
    }

    @Test
    fun `the lighthouse follows the hour of the day`() {
        assertEquals(ToeicScene.LIGHTHOUSE_NIGHT, ToeicScene.lighthouseAt(4))
        assertEquals(ToeicScene.LIGHTHOUSE_MORNING, ToeicScene.lighthouseAt(5))
        assertEquals(ToeicScene.LIGHTHOUSE_NOON, ToeicScene.lighthouseAt(11))
        assertEquals(ToeicScene.LIGHTHOUSE_DUSK, ToeicScene.lighthouseAt(16))
        assertEquals(ToeicScene.LIGHTHOUSE_NIGHT, ToeicScene.lighthouseAt(18))
    }

    @Test
    fun `a member is greeted by their given name`() {
        fun givenName(fullName: String) = Viewer.Member(fullName, email = "lan@b.c").givenName

        assertEquals("Minh Anh", givenName("Nguyễn Minh Anh"))
        assertEquals("Bảo Ngân", givenName("Trần Thị Bảo  Ngân "))
        assertEquals("Hà", givenName("Trần Hà"))
        assertEquals("Hà", givenName("Hà"))
        assertEquals("lan", givenName(" "))
    }

    @Test
    fun `greeting follows the hour of the day`() {
        assertEquals(TimeOfDay.EVENING, TimeOfDay.fromHour(4))
        assertEquals(TimeOfDay.MORNING, TimeOfDay.fromHour(5))
        assertEquals(TimeOfDay.MORNING, TimeOfDay.fromHour(11))
        assertEquals(TimeOfDay.AFTERNOON, TimeOfDay.fromHour(12))
        assertEquals(TimeOfDay.AFTERNOON, TimeOfDay.fromHour(17))
        assertEquals(TimeOfDay.EVENING, TimeOfDay.fromHour(18))
        assertEquals(TimeOfDay.EVENING, TimeOfDay.fromHour(0))
    }
}

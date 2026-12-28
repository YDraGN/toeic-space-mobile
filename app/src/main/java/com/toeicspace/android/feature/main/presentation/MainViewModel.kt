package com.toeicspace.android.feature.main.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.Clock
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.data.repository.ThemeRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.core.model.ThemePreference
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.feature.profile.domain.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** Who is using the shell. Derived from [SessionState], so it works offline. */
sealed interface Viewer {
    data object Guest : Viewer

    data class Member(
        val fullName: String,
        val email: String,
        /** Shown in the rail and the top bar once the profile has been fetched. */
        val avatarUrl: String? = null,
        val role: UserRole = UserRole.User,
    ) : Viewer {
        /**
         * What to call them. Vietnamese names put the family name first, and the given name is
         * often two words: "Nguyễn Minh Anh" is "Minh Anh". Without a name, the email's first part.
         */
        val givenName: String
            get() {
                val words = fullName.split(' ').filter { it.isNotBlank() }
                return when (words.size) {
                    0 -> email.substringBefore('@')
                    1, 2 -> words.last()
                    else -> words.takeLast(2).joinToString(" ")
                }
            }
    }
}

/** Same hours as the web teacher shell: morning 5–11, afternoon 12–17, evening otherwise. */
enum class TimeOfDay {
    MORNING,
    AFTERNOON,
    EVENING,
    ;

    companion object {
        fun fromHour(hour: Int): TimeOfDay =
            when (hour) {
                in 5..11 -> MORNING
                in 12..17 -> AFTERNOON
                else -> EVENING
            }
    }
}

sealed interface MainUiState {
    data object Loading : MainUiState

    data class Ready(
        val viewer: Viewer,
        val timeOfDay: TimeOfDay,
        val homeScene: ToeicScene = ToeicScene.LIGHTHOUSE_MORNING,
    ) : MainUiState

    /** Signed out here, or the session expired on the server: the user has to sign in again. */
    data object SessionEnded : MainUiState
}

@HiltViewModel
class MainViewModel
    @Inject
    constructor(
        private val sessionRepository: SessionRepository,
        private val profileRepository: ProfileRepository,
        private val clock: Clock,
        private val themeRepository: ThemeRepository,
    ) : ViewModel() {
        private val hour = MutableStateFlow(currentHour())

        init {
            // The session only knows name and email; the avatar comes with the full profile, fetched
            // once per signed-in account.
            viewModelScope.launch {
                sessionRepository.session
                    .filterIsInstance<SessionState.Ready>()
                    .mapNotNull { it.user?.id }
                    .distinctUntilChanged()
                    .collect { profileRepository.refresh() }
            }
        }

        val uiState: StateFlow<MainUiState> =
            combine(
                sessionRepository.session,
                profileRepository.profile,
                hour,
            ) { session, profile, hour ->
                Triple(session, profile?.avatarUrl, hour)
            }.map { (session, avatarUrl, hour) ->
                val viewer =
                    when {
                        session !is SessionState.Ready -> return@map MainUiState.Loading
                        session.user != null ->
                            Viewer.Member(
                                fullName = session.user.fullName,
                                email = session.user.email,
                                avatarUrl = avatarUrl,
                                role = session.user.role,
                            )
                        session.isGuest -> Viewer.Guest
                        else -> return@map MainUiState.SessionEnded
                    }
                MainUiState.Ready(
                    viewer = viewer,
                    timeOfDay = TimeOfDay.fromHour(hour),
                    homeScene = ToeicScene.lighthouseAt(hour),
                )
            }.stateIn(
                scope = viewModelScope,
                // Eagerly, not WhileSubscribed: while a page above the shell (course detail, account
                // info) is open, nothing collects this. A restart on return would emit Loading
                // first, drop the shell for a frame and lose its tab back stack, so Back would land
                // on the start tab instead of the tab the learner came from.
                started = SharingStarted.Eagerly,
                initialValue = MainUiState.Loading,
            )

        /** Back in the app, maybe in another part of the day: the greeting and the scene follow. */
        fun onResume() {
            hour.value = currentHour()
        }

        /** The key in the header: from now on this look, whatever the device is set to. */
        fun onThemeToggle(isDark: Boolean) {
            viewModelScope.launch {
                themeRepository.setTheme(
                    if (isDark) ThemePreference.DARK else ThemePreference.LIGHT,
                )
            }
        }

        fun onSignOutClick() {
            viewModelScope.launch { sessionRepository.signOut() }
        }

        private fun currentHour(): Int =
            Instant.ofEpochMilli(clock.nowMillis()).atZone(ZoneId.systemDefault()).hour
    }

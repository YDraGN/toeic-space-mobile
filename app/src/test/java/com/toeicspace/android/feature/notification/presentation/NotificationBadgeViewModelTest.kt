package com.toeicspace.android.feature.notification.presentation

import com.toeicspace.android.core.model.AuthUser
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.testing.FakeNotificationRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class NotificationBadgeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeNotificationRepository().apply { serverUnread = 4 }

    @Test
    fun `guests have no count, an account gets its own and loses it on sign out`() =
        runTest {
            val session = FakeSessionRepository(isOnboardingCompleted = true, isGuest = true)
            val viewModel = NotificationBadgeViewModel(session, repository)
            viewModel.onResume()
            assertEquals(0, viewModel.unreadCount.value)

            session.signIn(AuthUser("u1", "Lan", "lan@example.com", UserRole.User))
            assertEquals(4, viewModel.unreadCount.value)

            repository.serverUnread = 6
            viewModel.onResume()
            assertEquals(6, viewModel.unreadCount.value)

            session.signOut()
            viewModel.onResume()
            assertEquals(0, viewModel.unreadCount.value)
        }
}

package com.toeicspace.android.feature.notification.presentation

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.model.AuthUser
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.feature.notification.domain.NotificationTarget
import com.toeicspace.android.testing.FakeNotificationRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class NotificationTapViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeNotificationRepository().apply { serverUnread = 2 }
    private val session =
        FakeSessionRepository(
            isOnboardingCompleted = true,
            user = AuthUser("u1", "Lan", "lan@example.com", UserRole.User),
        )
    private val viewModel = NotificationTapViewModel(session, repository)

    private fun tap(vararg data: Pair<String, String>) = viewModel.onTapped(mapOf(*data)::get)

    @Test
    fun `a tap waits with its page, marks it read and refreshes the bell`() {
        tap(
            "notificationId" to "n1",
            "type" to "AssignmentPublished",
            "relatedEntityId" to "c1",
            "navigationPath" to "/my-classes/c1?assignmentId=a1",
        )

        assertEquals(
            NotificationTap(NotificationTarget.Assignment("c1", "a1")),
            viewModel.pending.value,
        )
        assertEquals(listOf("n1"), repository.markedRead)
        assertEquals(2, repository.unreadCount.value)

        viewModel.onOpened()
        assertNull(viewModel.pending.value)
    }

    @Test
    fun `news without a page of its own opens the list`() {
        tap("notificationId" to "n1", "type" to "SomethingNew")

        assertEquals(NotificationTap(target = null), viewModel.pending.value)
    }

    @Test
    fun `opening the app any other way is not a tap`() {
        tap("google.message_id" to "0:1", "type" to "AssignmentPublished")

        assertNull(viewModel.pending.value)
        assertEquals(emptyList<String>(), repository.markedRead)
    }

    @Test
    fun `a notification left over from a signed-out account is ignored`() {
        session.expireSession()
        tap("notificationId" to "n1", "type" to "GradePublished")

        assertNull(viewModel.pending.value)
        assertEquals(emptyList<String>(), repository.markedRead)
    }

    @Test
    fun `the page opens even when marking it read fails`() {
        repository.error = AppError.Network
        tap("notificationId" to "n1", "type" to "CourseEnrolled", "relatedEntityId" to "k1")

        assertEquals(NotificationTap(NotificationTarget.Course("k1")), viewModel.pending.value)
    }
}

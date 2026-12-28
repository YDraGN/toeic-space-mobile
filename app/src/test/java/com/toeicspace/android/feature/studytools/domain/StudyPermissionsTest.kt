package com.toeicspace.android.feature.studytools.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyPermissionsTest {
    private val all = StudyPermissions(canNotify = true, canUseExactAlarms = true)

    @Test
    fun `says nothing when everything is allowed`() {
        assertNull(all.notice())
    }

    @Test
    fun `notifications come before exact alarms`() {
        val nothing = StudyPermissions(canNotify = false, canUseExactAlarms = false)
        assertEquals(PermissionNotice.NOTIFICATIONS_OFF, nothing.notice())
        assertEquals(PermissionNotice.MAY_BE_LATE, all.copy(canUseExactAlarms = false).notice())
    }

    @Test
    fun `asks for notifications once, and only when they are off`() {
        val off = all.copy(canNotify = false)
        assertTrue(off.shouldAskForNotifications(wasAsked = false))
        assertFalse(off.shouldAskForNotifications(wasAsked = true))
        assertFalse(all.shouldAskForNotifications(wasAsked = false))
    }
}

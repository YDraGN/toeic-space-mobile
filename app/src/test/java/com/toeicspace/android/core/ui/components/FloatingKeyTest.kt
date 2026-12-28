package com.toeicspace.android.core.ui.components

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingKeyTest {
    private val reach = Offset(300f, 600f)

    @Test
    fun `the key moves to the nearer side`() {
        assertTrue(isNearLeft(x = 140f, reach = reach.x))
        assertFalse(isNearLeft(x = 160f, reach = reach.x))
    }

    @Test
    fun `the key cannot be dragged off the page`() {
        assertEquals(Offset(0f, 600f), Offset(-20f, 700f).within(reach))
        assertEquals(Offset(300f, 0f), Offset(310f, -5f).within(reach))
        assertEquals(Offset(120f, 80f), Offset(120f, 80f).within(reach))
    }
}

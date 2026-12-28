package com.toeicspace.android.core.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class EvenButtonRowTest {
    @Test
    fun `buttons that fit stay in one row`() {
        assertEquals(listOf(listOf(0, 1)), splitIntoRows(listOf(100, 120), width = 240, gap = 8))
    }

    @Test
    fun `the last button moves down when a label would wrap`() {
        assertEquals(
            listOf(listOf(0, 1), listOf(2)),
            splitIntoRows(listOf(100, 100, 100), width = 240, gap = 8),
        )
    }

    @Test
    fun `labels that fit an even share get one`() {
        assertEquals(listOf(116, 116), shareWidth(listOf(100, 80), width = 240, gap = 8))
    }

    @Test
    fun `a long label takes room from a short one instead of wrapping`() {
        assertEquals(listOf(146, 86), shareWidth(listOf(140, 80), width = 240, gap = 8))
    }
}

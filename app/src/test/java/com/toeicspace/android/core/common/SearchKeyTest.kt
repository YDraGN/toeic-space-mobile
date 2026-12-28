package com.toeicspace.android.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchKeyTest {
    @Test
    fun `case and Vietnamese marks do not count`() {
        assertEquals("doi song hang ngay", " Đời sống HẰNG ngày ".searchKey())
    }

    @Test
    fun `every typed word must be somewhere in the texts`() {
        assertTrue(matchesSearch("coffee daily", "How to order coffee", "English Daily"))
        assertTrue(matchesSearch("  ca  phe ", "Gọi cà phê", null))
        assertFalse(matchesSearch("coffee tea", "How to order coffee"))
    }

    @Test
    fun `a blank search matches everything`() {
        assertTrue(matchesSearch(" ", "anything"))
    }
}

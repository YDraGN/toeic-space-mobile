package com.toeicspace.android.feature.vocabulary.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecallWordTest {
    @Test
    fun `spaces, hyphens, capitals and accents are not asked for`() {
        assertEquals("checkin", RecallWord("Check-in").letters)
        assertEquals("resume", RecallWord("résumé").letters)
        assertTrue(RecallWord("take off").isRight("takeoff"))
    }

    @Test
    fun `input keeps only letters and never outgrows the word`() {
        assertEquals("banana", RecallWord("banana").accept("Ba na-naXY"))
    }

    @Test
    fun `a hint keeps what is right and replaces the rest`() {
        val word = RecallWord("banana")
        assertEquals("b", word.withNextLetter(""))
        assertEquals("ban", word.withNextLetter("ba"))
        assertEquals("ban", word.withNextLetter("baxx"))
        assertFalse(word.isComplete("ban"))
    }
}

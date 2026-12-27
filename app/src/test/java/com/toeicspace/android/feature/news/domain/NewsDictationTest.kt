package com.toeicspace.android.feature.news.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class NewsDictationTest {
    @Test
    fun `words match the server's tokens and hide their letters`() {
        val sentence = NewsSentence("p1s1", "It’s a  four-day week — “really,” 2026.", "")

        val words = sentence.dictationWords()

        assertEquals(listOf("It’s", "a", "four-day", "week", "“really,”", "2026."), words)
        assertEquals(
            listOf("____", "_", "____-___", "____", "“______,”", "____."),
            words.map(::maskedWord),
        )
    }
}

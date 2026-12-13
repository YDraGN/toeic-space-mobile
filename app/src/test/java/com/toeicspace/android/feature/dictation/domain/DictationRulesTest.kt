package com.toeicspace.android.feature.dictation.domain

import com.toeicspace.android.feature.dictation.presentation.play.SentenceSlot
import com.toeicspace.android.feature.dictation.presentation.play.nextPending
import org.junit.Assert.assertEquals
import org.junit.Test

class DictationRulesTest {
    @Test
    fun `stars follow the share of clean sentences`() {
        assertEquals(3, starsFor(cleanCount = 8, total = 10))
        assertEquals(2, starsFor(cleanCount = 5, total = 10))
        assertEquals(1, starsFor(cleanCount = 4, total = 10))
        assertEquals(1, starsFor(cleanCount = 0, total = 0))
    }

    @Test
    fun `stage key matches the web`() {
        assertEquals("toeic-L2-S5-C140", dictationStageKey(level = 2, stage = 5, courseId = 140))
    }

    @Test
    fun `a revealed word replaces the first wrong word and drops the rest`() {
        val hint = DictationHint(index = 1, word = "bananas", letter = null)

        assertEquals("The bananas ", applyHint("The food is", hint))
    }

    @Test
    fun `a revealed word is added after the last right word`() {
        assertEquals("The bananas ", applyHint("The", DictationHint(1, "bananas", null)))
    }

    @Test
    fun `a first letter starts the wrong word unless it already does`() {
        assertEquals("The b", applyHint("The food", DictationHint(1, null, "b")))
        assertEquals("The bana", applyHint("The bana", DictationHint(1, null, "b")))
        assertEquals("b", applyHint("", DictationHint(0, null, "b")))
    }

    @Test
    fun `a hint without a position changes nothing`() {
        assertEquals("The food", applyHint("The food", DictationHint(-1, null, null)))
    }

    @Test
    fun `vocab rounds group up to three short sentences and eight words`() {
        val words =
            listOf(1, 1, 2, 3, 4, 4, 4, 4, 4, 6).mapIndexed { i, sentence ->
                DictationVocabWord("w$i", "", "", "", sentence)
            }

        val chunks = planVocabChunks(words, total = 6)

        // 1–3 together (4 words), 4 alone (5 new words), 5–6 together; empty rounds are dropped.
        assertEquals(listOf(0 to 2, 3 to 3, 4 to 5), chunks.map { it.start to it.end })
        assertEquals(listOf(4, 5, 1), chunks.map { it.words.size })
    }

    @Test
    fun `next pending skips done and shut sentences and wraps around`() {
        val slots =
            listOf(
                SentenceSlot(1, 1, unlocked = true, done = false, clean = false),
                SentenceSlot(2, 2, unlocked = true, done = true, clean = true),
                SentenceSlot(3, 3, unlocked = true, done = false, clean = false),
                SentenceSlot(4, 4, unlocked = false, done = false, clean = false),
            )

        assertEquals(2, slots.nextPending(1))
        assertEquals(0, slots.nextPending(2))
        assertEquals(-1, slots.map { it.copy(done = true) }.nextPending(0))
    }
}

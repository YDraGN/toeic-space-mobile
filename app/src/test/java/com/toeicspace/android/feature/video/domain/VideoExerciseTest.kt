package com.toeicspace.android.feature.video.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoExerciseTest {
    private fun line(
        text: String,
        start: Double = 0.0,
        end: Double = 2.0,
    ) = TranscriptLine(index = 0, start = start, end = end, text = text, translation = null)

    private fun TranscriptLine.blankWords(levels: Map<String, String> = emptyMap()) =
        blanks(levels).map { words[it].tokenParts().word }

    @Test
    fun `longer sentences get more blanks and very short ones none`() {
        assertEquals(emptyList<String>(), line("Order coffee now").blankWords())
        assertEquals(listOf("station"), line("I walked to the station.").blankWords())
        assertEquals(
            listOf("ordered", "station"),
            line("We ordered some coffee near the old station yesterday, ok?")
                .blankWords(mapOf("ordered" to "B1", "station" to "C1")),
        )
    }

    @Test
    fun `common words, names, numbers and sounds are never hidden`() {
        assertEquals(
            listOf("lives"),
            line("[loud Music] He's lives in London with 300 of them").blankWords(),
        )
    }

    @Test
    fun `blanks are not side by side when there is another choice`() {
        val blanks = line("She bought expensive furniture and then a table").blanks()

        assertEquals(2, blanks.size)
        assertTrue(blanks[1] - blanks[0] > 1)
    }

    @Test
    fun `blanks ignore case and accents, and empty ones are left open`() {
        val line = line("We drink coffee at the station.")
        val blanks = listOf(2, 5)

        val first = ClozeTurn().type(2, " Cóffee").check(line, blanks)
        assertEquals(mapOf(2 to BlankResult.CORRECT), first.results)
        assertFalse(first.isDone(blanks))

        val second = first.type(5, "stasion").check(line, blanks)
        assertEquals(BlankResult.WRONG, second.results[5])
        assertEquals(null, second.type(5, "station").results[5])

        val shown = second.reveal(blanks)
        assertEquals(BlankResult.CORRECT, shown.results[2])
        assertEquals(BlankResult.SHOWN, shown.results[5])
        assertTrue(shown.isDone(blanks))
    }

    @Test
    fun `a rewritten sentence only needs the right words in order`() {
        val answer = line("[Music] Don't worry, it's fine!").spokenWords()
        assertEquals(listOf("Don't", "worry,", "it's", "fine!"), answer)

        assertEquals(
            RewriteStatus.CORRECT,
            RewriteTurn("dont worry its fine").check(answer).status,
        )
        assertEquals(RewriteTurn("  "), RewriteTurn("  ").check(answer))
    }

    @Test
    fun `one missed word does not spoil the words after it`() {
        val answer = line("Today we are going to order coffee").spokenWords()

        val turn = RewriteTurn("today we going to odor coffee").check(answer)

        assertEquals(setOf(0, 1, 3, 4, 6), turn.heard)
        assertEquals(RewriteStatus.WRITING, turn.status)
        assertEquals(setOf(2), turn.hint(answer).hinted)
        assertEquals(setOf(2, 5), turn.hint(answer).hint(answer).hinted)
    }

    @Test
    fun `the answer is shown after four wrong tries`() {
        val answer = line("Thank you").spokenWords()
        var turn = RewriteTurn("thanks")

        repeat(MISSES_TO_SHOW_ANSWER - 1) { turn = turn.check(answer) }
        assertFalse(turn.isDone)
        turn = turn.check(answer)

        assertEquals(RewriteStatus.SHOWN, turn.status)
    }

    @Test
    fun `a sentence stops where the next one starts`() {
        val lines = listOf(line("a", 0.0, 4.0), line("b", 3.0, 5.0), line("c", 6.0, 8.0))

        assertEquals(3.0, lines.stopSecondsAt(0), 0.0)
        assertEquals(5.0, lines.stopSecondsAt(1), 0.0)
        assertEquals(8.0, lines.stopSecondsAt(2), 0.0)
    }

    @Test
    fun `speaker marks and cues without words are dropped`() {
        val cues =
            listOf(">> Hello.", "- Hi  there", "♪ ♪", "...").map { SubtitleCue(0.0, 1.0, it) }

        assertEquals(listOf("Hello.", "Hi there"), cues.cleaned().map { it.text })
    }
}

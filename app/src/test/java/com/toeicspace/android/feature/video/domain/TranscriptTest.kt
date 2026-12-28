package com.toeicspace.android.feature.video.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TranscriptTest {
    private fun video(
        language: String,
        manual: List<String> = emptyList(),
        auto: List<String> = emptyList(),
    ) = OpenedVideo(
        videoId = "v",
        title = "",
        durationSeconds = 0,
        language = language,
        manual = manual.map { SubtitleLanguage(it, it) },
        auto = auto.map { SubtitleLanguage(it, it) },
    )

    @Test
    fun `the original language wins, its -orig track first`() {
        assertEquals(
            "en-orig",
            video("en", manual = listOf("en"), auto = listOf("aa", "en-orig")).sourceLanguage(),
        )
        assertEquals("en", video("en", manual = listOf("en", "vi")).sourceLanguage())
        assertEquals("en-GB", video("en", manual = listOf("en-GB")).sourceLanguage())
    }

    @Test
    fun `without a language a manual English track beats the alphabetical first code`() {
        assertEquals(
            "en-US",
            video("", manual = listOf("de", "en-US"), auto = listOf("aa")).sourceLanguage(),
        )
        assertEquals("en-orig", video("", auto = listOf("aa", "en-orig")).sourceLanguage())
    }

    @Test
    fun `no subtitle languages at all gives no source`() {
        assertNull(video("en").sourceLanguage())
    }

    @Test
    fun `lines pair with the closest translation and drop blank cues`() {
        val english =
            listOf(
                SubtitleCue(0.0, 2.0, "Hello\nthere."),
                SubtitleCue(2.0, 1.0, "   "),
                SubtitleCue(3.0, 2.0, "Next  line."),
                SubtitleCue(9.0, 1.0, "Alone."),
            )
        val vietnamese =
            listOf(SubtitleCue(0.1, 2.0, "Xin chào."), SubtitleCue(3.2, 2.0, "Câu sau."))

        val lines = buildTranscript(english, vietnamese)

        assertEquals(listOf("Hello there.", "Next line.", "Alone."), lines.map { it.text })
        assertEquals(listOf("Xin chào.", "Câu sau.", null), lines.map { it.translation })
        assertEquals(listOf(0, 1, 2), lines.map { it.index })
    }

    @Test
    fun `the active line is the last one that has started`() {
        val lines =
            buildTranscript(
                listOf(
                    SubtitleCue(1.0, 1.0, "a"),
                    SubtitleCue(3.0, 1.0, "b"),
                    SubtitleCue(6.0, 1.0, "c"),
                ),
                emptyList(),
            )

        assertEquals(-1, lines.activeIndexAt(0.5))
        assertEquals(0, lines.activeIndexAt(1.0))
        assertEquals(0, lines.activeIndexAt(2.5))
        assertEquals(1, lines.activeIndexAt(5.9))
        assertEquals(2, lines.activeIndexAt(100.0))
    }

    @Test
    fun `lookup words lose punctuation but keep apostrophes`() {
        assertEquals("latte", "Latte?".lookupWord())
        assertEquals("don't", "\"Don't,".lookupWord())
        assertEquals("", "—".lookupWord())
    }

    @Test
    fun `resume skips finished videos and both ends`() {
        fun progress(
            position: Int,
            completed: Boolean = false,
        ) = WatchProgress("v", position, durationSeconds = 300, percent = 0, completed = completed)

        assertEquals(0, null.resumeSeconds())
        assertEquals(0, progress(10).resumeSeconds())
        assertEquals(120, progress(120).resumeSeconds())
        assertEquals(0, progress(290).resumeSeconds())
        assertEquals(0, progress(120, completed = true).resumeSeconds())
    }

    @Test
    fun `tapping words grows, shrinks or restarts the phrase`() {
        assertEquals(2..3, (2..2).tapWord(3))
        assertEquals(1..3, (2..3).tapWord(1))
        assertEquals(2..2, (2..2).tapWord(2))
        assertEquals(2..3, (1..3).tapWord(1))
        assertEquals(1..2, (1..3).tapWord(3))
        assertEquals(2..2, (1..3).tapWord(2))
        assertEquals(7..7, (1..3).tapWord(7))
        // Five words is the most the server looks up.
        assertEquals(5..5, (0..4).tapWord(5))
    }

    @Test
    fun `a phrase is sent without punctuation`() {
        val line = TranscriptLine(0, 0.0, 1.0, "\"Look forward — to it,\" she said.", null)

        assertEquals("look forward to it", line.phraseAt(0..4))
        assertEquals("", line.phraseAt(2..2))
    }
}

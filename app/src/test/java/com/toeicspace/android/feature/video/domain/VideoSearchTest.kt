package com.toeicspace.android.feature.video.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoSearchTest {
    private fun video(
        id: String,
        title: String,
        channel: String = "",
    ) = CatalogVideo(id, title, 60, channel, "", "", null)

    private fun topic(
        title: String,
        vararg videos: CatalogVideo,
    ) = CatalogTopic(title, title, videos.toList(), hasMore = false, nextOffset = 0)

    private val topics =
        listOf(
            topic("Du lịch", video("a", "At the airport"), video("b", "Hotel check-in", "TED")),
            topic("Công việc", video("b", "Hotel check-in", "TED"), video("c", "Small talk")),
        )

    @Test
    fun `videos are found by title, channel and topic, each once`() {
        assertEquals(listOf("a"), topics.searchVideos("airport").map { it.videoId })
        assertEquals(listOf("b"), topics.searchVideos("ted").map { it.videoId })
        assertEquals(listOf("a", "b"), topics.searchVideos("du lich").map { it.videoId })
        assertTrue(topics.searchVideos("cooking").isEmpty())
    }

    @Test
    fun `transcript lines are found in either language`() {
        val lines =
            listOf(
                TranscriptLine(0, 0.0, 1.0, "Good morning.", "Chào buổi sáng."),
                TranscriptLine(1, 1.0, 2.0, "A coffee, please.", "Cho tôi một ly cà phê."),
                TranscriptLine(2, 2.0, 3.0, "Thank you.", null),
            )
        assertEquals(listOf(1), lines.searchLines("coffee"))
        assertEquals(listOf(0), lines.searchLines("buoi sang"))
        assertEquals(listOf(0, 1, 2), lines.searchLines(""))
    }
}

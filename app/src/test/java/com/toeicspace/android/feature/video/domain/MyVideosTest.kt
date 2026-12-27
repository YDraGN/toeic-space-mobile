package com.toeicspace.android.feature.video.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MyVideosTest {
    @Test
    fun `every YouTube link form gives the video id`() {
        listOf(
            "R1vskiVDwl4",
            "  https://www.youtube.com/watch?v=R1vskiVDwl4 ",
            "https://m.youtube.com/watch?app=desktop&v=R1vskiVDwl4&t=12s",
            "https://www.youtube.com/watch?v=R1vskiVDwl4#t=30",
            "https://youtu.be/R1vskiVDwl4?si=abcdef",
            "youtu.be/R1vskiVDwl4",
            "https://www.youtube.com/shorts/R1vskiVDwl4?feature=share",
            "https://www.youtube.com/embed/R1vskiVDwl4",
            "https://www.youtube.com/live/R1vskiVDwl4",
        ).forEach { assertEquals(it, "R1vskiVDwl4", youTubeVideoId(it)) }
    }

    @Test
    fun `links without a video are refused`() {
        listOf(
            "",
            "hello",
            "https://www.youtube.com/@channel",
            "https://www.youtube.com/playlist?list=PL123",
            "https://youtu.be/",
            "https://www.youtube.com/watch?v=short",
        ).forEach { assertNull(it, youTubeVideoId(it)) }
    }
}

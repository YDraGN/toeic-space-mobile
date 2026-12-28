package com.toeicspace.android.feature.profile.data.avatar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoxBlurTest {
    @Test
    fun `a flat color stays the same up to the edges`() {
        val pixels = IntArray(5 * 3) { 0xFF336699.toInt() }

        boxBlur(pixels, width = 5, height = 3, radius = 2)

        assertTrue(pixels.all { it == 0xFF336699.toInt() })
    }

    @Test
    fun `a hard edge turns into a slope`() {
        val width = 20
        val pixels = IntArray(width * 2) { if (it % width < 10) 0xFF000000.toInt() else -1 }

        boxBlur(pixels, width = width, height = 2, radius = 2)

        val row = pixels.take(width).map { it and 0xFF }
        assertEquals(0, row.first())
        assertEquals(255, row.last())
        assertEquals(row.sorted(), row)
        assertTrue(row[9] in 60..195)
        assertEquals(row, pixels.drop(width).map { it and 0xFF })
    }
}

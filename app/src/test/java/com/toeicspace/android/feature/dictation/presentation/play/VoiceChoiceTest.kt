package com.toeicspace.android.feature.dictation.presentation.play

import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceChoiceTest {
    private val applied = mutableListOf<String>()

    @Test
    fun `picking a voice does not apply it`() {
        val choice = VoiceChoice(current = "andrew")

        choice.pick("emma")

        assertEquals("emma", choice.picked)
        assertEquals(emptyList<String>(), applied)
    }

    @Test
    fun `confirming applies the last voice picked`() {
        val choice = VoiceChoice(current = "andrew")
        choice.pick("emma")
        choice.pick("ryan")

        choice.confirm(applied::add)

        assertEquals(listOf("ryan"), applied)
    }

    @Test
    fun `confirming the voice in use changes nothing`() {
        val choice = VoiceChoice(current = "andrew")
        choice.pick("emma")
        choice.pick("andrew")

        choice.confirm(applied::add)

        assertEquals(emptyList<String>(), applied)
    }
}

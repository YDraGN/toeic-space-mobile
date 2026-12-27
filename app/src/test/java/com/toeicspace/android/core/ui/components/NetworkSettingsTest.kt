package com.toeicspace.android.core.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkSettingsTest {
    private val panel = "android.settings.panel.action.INTERNET_CONNECTIVITY"
    private val wifi = "android.settings.WIFI_SETTINGS"
    private val settings = "android.settings.SETTINGS"

    @Test
    fun `the internet panel comes first from Android 10`() {
        assertEquals(listOf(panel, wifi, settings), networkSettingsActions(sdkInt = 29))
        assertEquals(listOf(panel, wifi, settings), networkSettingsActions(sdkInt = 36))
    }

    @Test
    fun `Android 9 has no panel and starts at the Wi-Fi page`() {
        assertEquals(listOf(wifi, settings), networkSettingsActions(sdkInt = 28))
    }

    @Test
    fun `a page that cannot open hands over to the next one, and only then`() {
        val tried = mutableListOf<String>()
        val opened =
            openFirstAvailable(networkSettingsActions(sdkInt = 30)) { action ->
                tried += action
                action == wifi
            }
        assertTrue(opened)
        assertEquals(listOf(panel, wifi), tried)
    }

    @Test
    fun `a device that opens none of them reports it`() {
        assertFalse(openFirstAvailable(networkSettingsActions(sdkInt = 30)) { false })
    }
}

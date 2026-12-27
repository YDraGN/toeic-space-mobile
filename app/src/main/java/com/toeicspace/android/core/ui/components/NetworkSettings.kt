package com.toeicspace.android.core.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

/**
 * Pages where the learner can turn a connection on, best first. The internet panel opens over the
 * app with the Wi-Fi switch in it. ACTION_WIRELESS_SETTINGS is left out on purpose: MIUI opens its
 * "Connection & sharing" page for it, which has no Wi-Fi switch.
 */
internal fun networkSettingsActions(sdkInt: Int): List<String> =
    buildList {
        if (sdkInt >= Build.VERSION_CODES.Q) add(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        add(Settings.ACTION_WIFI_SETTINGS)
        add(Settings.ACTION_SETTINGS)
    }

/** Tries [actions] in order until [open] manages one; false when none could be opened. */
internal fun openFirstAvailable(
    actions: List<String>,
    open: (action: String) -> Boolean,
): Boolean = actions.any(open)

internal fun Context.openNetworkSettings() {
    // Some locked-down devices hide every one of them; Retry is still there.
    openFirstAvailable(networkSettingsActions(Build.VERSION.SDK_INT), ::tryOpen)
}

private fun Context.tryOpen(action: String): Boolean =
    try {
        startActivity(Intent(action))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        // The page exists but this maker does not let other apps open it.
        false
    }

package com.toeicspace.android.core.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * Opens a system picker (photo, file) once at a time. On a slow phone the picker takes a while to
 * cover the page; taps made meanwhile would each open another one on top.
 */
@Composable
fun <I, O> rememberPickerLauncher(
    contract: ActivityResultContract<I, O>,
    onResult: (O) -> Unit,
): (I) -> Unit {
    var isOpen by remember { mutableStateOf(false) }
    val launcher =
        rememberLauncherForActivityResult(contract) { result ->
            isOpen = false
            onResult(result)
        }
    // Back on the page the picker is gone, also when it never sent a result.
    LifecycleResumeEffect(launcher) {
        isOpen = false
        onPauseOrDispose { }
    }
    return { input ->
        if (!isOpen) {
            isOpen = true
            launcher.launch(input)
        }
    }
}

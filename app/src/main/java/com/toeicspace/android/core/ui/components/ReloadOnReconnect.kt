package com.toeicspace.android.core.ui.components

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.currentCompositeKeyHashCode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.network.NetworkMonitor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

/** For [ReloadOnReconnect]; MainActivity provides the real one. Null: nothing reloads by itself. */
val LocalNetworkMonitor = staticCompositionLocalOf<NetworkMonitor?> { null }

/**
 * Wait before each automatic reload after the network returns. Wi-Fi can report "connected" a few
 * seconds before addresses resolve, so a failed first try gets two more, then the learner decides.
 */
private val ReloadDelaysMillis = listOf(500L, 3_000L, 8_000L)

/** Follow-ups belong to the reconnection, not to a failure met minutes later. */
private const val FOLLOW_UP_WINDOW_MILLIS = 60_000L

/**
 * Calls [onReload] by itself when the device gets its network back while [error] is on screen, also
 * when that happened behind the system settings or another page. [ErrorState] and [OfflineBanner]
 * already do this; a page with its own error layout calls it next to that layout.
 *
 * Only for plain loads: [onReload] must not send, create or submit anything.
 */
@Composable
fun ReloadOnReconnect(
    error: AppError,
    onReload: () -> Unit,
) {
    val networkMonitor = LocalNetworkMonitor.current ?: return
    // Previews have no owner.
    LocalViewModelStoreOwner.current ?: return
    val reloads = viewModel { ReconnectReloads() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val place = currentCompositeKeyHashCode
    val currentOnReload by rememberUpdatedState(onReload)
    LaunchedEffect(networkMonitor, reloads, lifecycleOwner, place, error) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            reloads.watch(place, error, networkMonitor.isOnline) { currentOnReload() }
        }
    }
}

/**
 * Counts the automatic reloads of each error on one page. Kept per page rather than in the
 * composition because the error leaves the screen while its reload runs: remembering the count
 * there would start it again after every failure and never stop.
 */
internal class ReconnectReloads(
    private val nowMillis: () -> Long = SystemClock::elapsedRealtime,
) : ViewModel() {
    private class Turn(
        var reloads: Int = 0,
        var firstReloadAt: Long = 0,
    )

    /** One entry per error seen while offline; each time offline again starts it afresh. */
    private val turns = mutableMapOf<Any, Turn>()

    /** Runs for as long as [error] is visible at [place]. */
    suspend fun watch(
        place: Any,
        error: AppError,
        isOnline: Flow<Boolean>,
        reload: () -> Unit,
    ) = isOnline.collectLatest { online ->
        if (!online) {
            if (error == AppError.Network) turns[place] = Turn()
            return@collectLatest
        }
        val turn = turns[place] ?: return@collectLatest
        while (turn.allowsReload(error)) {
            delay(ReloadDelaysMillis[turn.reloads])
            if (turn.reloads == 0) turn.firstReloadAt = nowMillis()
            turn.reloads++
            reload()
        }
    }

    /**
     * Being offline starts the reloads. Later ones also follow a server that did not answer: that is
     * how a request fails when the network is back but the internet behind it is not yet.
     */
    private fun Turn.allowsReload(error: AppError): Boolean =
        when (reloads) {
            0 -> error == AppError.Network
            in ReloadDelaysMillis.indices ->
                error.isConnectivityError && nowMillis() - firstReloadAt < FOLLOW_UP_WINDOW_MILLIS
            else -> false
        }
}

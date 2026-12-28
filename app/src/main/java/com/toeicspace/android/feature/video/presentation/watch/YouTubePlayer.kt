package com.toeicspace.android.feature.video.presentation.watch

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.toeicspace.android.BuildConfig
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.theme.VideoBackdrop
import java.util.Locale

private const val VIDEO_ASPECT_RATIO = 16f / 9f

/**
 * How the app names itself to YouTube, sent as the page's referrer. YouTube asks for the application id written as an
 * address and refuses to play for an empty referrer or for its own (errors 152/153):
 * https://developers.google.com/youtube/terms/required-minimum-functionality#set-the-referer
 */
private const val PLAYER_ORIGIN = "https://${BuildConfig.APPLICATION_ID}"

/** IFrame player state: playing. */
private const val STATE_PLAYING = 1

/** Only YouTube ids reach the page, so nothing else can be injected into it. */
private val VideoIdPattern = Regex("^[A-Za-z0-9_-]{6,20}$")

/** What the screen can ask of the player. Calls before the page is ready are dropped. */
class YouTubePlayerController {
    internal var webView: WebView? = null
    internal var ready = false

    fun play() = run("player.playVideo()")

    fun pause() = run("player.pauseVideo()")

    /** 1.0 is the normal speed. */
    fun setRate(rate: Double) = run(String.format(Locale.US, "player.setPlaybackRate(%.2f)", rate))

    fun seekTo(seconds: Double) =
        run(String.format(Locale.US, "player.seekTo(%.2f, true)", seconds.coerceAtLeast(0.0)))

    private fun run(script: String) {
        if (!ready) return
        webView?.evaluateJavascript("if (window.player) { $script }", null)
    }
}

/**
 * A YouTube IFrame player in a WebView, the only way the app may play these videos (YouTube's terms forbid
 * extracting the stream). The page reports its clock through a JavaScript bridge: [onTime] a few times a second
 * while playing, [onPlayingChange] and [onError] (IFrame codes 2, 5, 100, 101, 150…). It pauses when the app goes
 * to the background and is destroyed with the screen.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun YouTubePlayer(
    videoId: String,
    startSeconds: Int,
    controller: YouTubePlayerController,
    onTime: (position: Double, duration: Double) -> Unit,
    onPlayingChange: (Boolean) -> Unit,
    onError: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentOnTime by rememberUpdatedState(onTime)
    val currentOnPlaying by rememberUpdatedState(onPlayingChange)
    val currentOnError by rememberUpdatedState(onError)
    val description = stringResource(R.string.video_cd_player)
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    val webView =
        remember(videoId) {
            WebView(context).apply {
                // Without a size of its own the WebView counts as wrap_content, and "height: 100%" in the page is 0.
                layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
                setBackgroundColor(VideoBackdrop.toArgb())
                settings.javaScriptEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.domStorageEnabled = true
                webChromeClient = WebChromeClient()
                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun onReady() {
                            mainHandler.post { controller.ready = true }
                        }

                        @JavascriptInterface
                        fun onState(state: Int) {
                            mainHandler.post { currentOnPlaying(state == STATE_PLAYING) }
                        }

                        @JavascriptInterface
                        fun onTime(
                            position: Double,
                            duration: Double,
                        ) {
                            mainHandler.post { currentOnTime(position, duration) }
                        }

                        @JavascriptInterface
                        fun onError(code: Int) {
                            mainHandler.post { currentOnError(code) }
                        }
                    },
                    BRIDGE_NAME,
                )
            }
        }

    LaunchedEffect(webView) {
        controller.webView = webView
        controller.ready = false
        if (VideoIdPattern.matches(videoId)) {
            webView.loadDataWithBaseURL(
                PLAYER_ORIGIN,
                playerPage(videoId, startSeconds),
                "text/html",
                "utf-8",
                null,
            )
        } else {
            currentOnError(INVALID_ID_ERROR)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, webView) {
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> {
                        controller.pause()
                        webView.onPause()
                    }
                    Lifecycle.Event.ON_RESUME -> webView.onResume()
                    else -> Unit
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            controller.ready = false
            controller.webView = null
            webView.stopLoading()
            webView.removeJavascriptInterface(BRIDGE_NAME)
            webView.destroy()
        }
    }

    AndroidView(
        factory = { webView },
        modifier =
            modifier
                .fillMaxWidth()
                .aspectRatio(VIDEO_ASPECT_RATIO)
                .background(VideoBackdrop)
                .semantics { contentDescription = description }
                .testTag(TestTags.VIDEO_PLAYER),
    )
}

private const val BRIDGE_NAME = "ToeicSpacePlayer"

/** Reported when the id is not a YouTube id; the IFrame API uses 2 for the same case. */
private const val INVALID_ID_ERROR = 2

private fun playerPage(
    videoId: String,
    startSeconds: Int,
): String =
    """
    <!DOCTYPE html>
    <html><head>
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="referrer" content="strict-origin-when-cross-origin">
    <style>html,body{margin:0;padding:0;height:100%;background:#000;overflow:hidden}#player{width:100%;height:100%}</style>
    </head><body>
    <div id="player"></div>
    <script src="https://www.youtube.com/iframe_api"></script>
    <script>
    var player, timer;
    function tick() {
      if (player && player.getCurrentTime) $BRIDGE_NAME.onTime(player.getCurrentTime(), player.getDuration() || 0);
    }
    function onYouTubeIframeAPIReady() {
      player = new YT.Player('player', {
        videoId: '$videoId',
        playerVars: { playsinline: 1, rel: 0, start: ${startSeconds.coerceAtLeast(
        0,
    )}, cc_load_policy: 0,
                      iv_load_policy: 3, origin: '$PLAYER_ORIGIN' },
        events: {
          onReady: function () { $BRIDGE_NAME.onReady(); tick(); },
          onStateChange: function (e) {
            $BRIDGE_NAME.onState(e.data);
            clearInterval(timer);
            if (e.data === 1) timer = setInterval(tick, 250);
            tick();
          },
          onError: function (e) { $BRIDGE_NAME.onError(e.data); }
        }
      });
    }
    </script>
    </body></html>
    """.trimIndent()

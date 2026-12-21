package com.toeicspace.android.feature.video.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navOptions
import com.toeicspace.android.feature.video.presentation.catalog.VideoCatalogRoute
import com.toeicspace.android.feature.video.presentation.watch.VideoWatchRoute
import kotlinx.serialization.Serializable

/** The video catalog, full screen above the shell (opened from the Practice hub). */
@Serializable
data object VideoCatalogDestination

/** One video with its bilingual transcript. [title] fills the top bar until the video is opened. */
@Serializable
data class VideoWatchDestination(
    val videoId: String,
    val title: String = "",
) {
    companion object {
        /** Argument keys, the property names above, for reading them from a SavedStateHandle. */
        const val ARG_VIDEO_ID = "videoId"
        const val ARG_TITLE = "title"
    }
}

private val SingleTop = navOptions { launchSingleTop = true }

fun NavController.navigateToVideoCatalog() = navigate(VideoCatalogDestination, SingleTop)

fun NavController.navigateToVideoWatch(
    videoId: String,
    title: String,
) = navigate(VideoWatchDestination(videoId, title), SingleTop)

fun NavGraphBuilder.videoScreens(
    onBack: () -> Unit,
    onVideoClick: (videoId: String, title: String) -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
) {
    composable<VideoCatalogDestination> {
        VideoCatalogRoute(onBackClick = onBack, onVideoClick = onVideoClick)
    }
    composable<VideoWatchDestination> {
        VideoWatchRoute(
            onBackClick = onBack,
            onSignInClick = onSignInClick,
            onSignUpClick = onSignUpClick,
        )
    }
}

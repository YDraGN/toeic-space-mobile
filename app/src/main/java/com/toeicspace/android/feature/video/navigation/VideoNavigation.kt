package com.toeicspace.android.feature.video.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navOptions
import com.toeicspace.android.feature.video.presentation.catalog.VideoCatalogRoute
import com.toeicspace.android.feature.video.presentation.mine.MyVideosRoute
import com.toeicspace.android.feature.video.presentation.path.LearningPathRoute
import com.toeicspace.android.feature.video.presentation.watch.VideoWatchRoute
import kotlinx.serialization.Serializable

/** The video catalog, full screen above the shell (opened from the Practice hub). */
@Serializable
data object VideoCatalogDestination

/** "Video của tôi": the learner's videos and adding one by link. */
@Serializable
data object MyVideosDestination

/** The listening path, easy to hard. */
@Serializable
data object LearningPathDestination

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

fun NavController.navigateToMyVideos() = navigate(MyVideosDestination, SingleTop)

fun NavController.navigateToLearningPath() = navigate(LearningPathDestination, SingleTop)

fun NavController.navigateToVideoWatch(
    videoId: String,
    title: String,
) = navigate(VideoWatchDestination(videoId, title), SingleTop)

fun NavGraphBuilder.videoScreens(
    onBack: () -> Unit,
    onVideoClick: (videoId: String, title: String) -> Unit,
    onMyVideosClick: () -> Unit,
    onPathClick: () -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
) {
    composable<VideoCatalogDestination> {
        VideoCatalogRoute(
            onBackClick = onBack,
            onVideoClick = onVideoClick,
            onMyVideosClick = onMyVideosClick,
            onPathClick = onPathClick,
        )
    }
    composable<MyVideosDestination> {
        MyVideosRoute(
            onBackClick = onBack,
            onVideoClick = onVideoClick,
            onSignInClick = onSignInClick,
            onSignUpClick = onSignUpClick,
        )
    }
    composable<LearningPathDestination> {
        LearningPathRoute(onBackClick = onBack, onVideoClick = onVideoClick)
    }
    composable<VideoWatchDestination> {
        VideoWatchRoute(
            onBackClick = onBack,
            onSignInClick = onSignInClick,
            onSignUpClick = onSignUpClick,
        )
    }
}

package com.toeicspace.android.feature.news.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navOptions
import com.toeicspace.android.feature.news.presentation.article.NewsArticleRoute
import com.toeicspace.android.feature.news.presentation.list.NewsListRoute
import kotlinx.serialization.Serializable

/** The news library, full screen above the shell (opened from the Practice hub). */
@Serializable
data object NewsListDestination

/** One article, full screen above the shell, so the reader has the whole height. */
@Serializable
data class NewsArticleDestination(
    val slug: String,
) {
    companion object {
        /** The argument key, the property name above, for reading it from a SavedStateHandle. */
        const val ARG_SLUG = "slug"
    }
}

/** Tapping a card twice opens one copy, not a stack of them. */
private val SingleTop = navOptions { launchSingleTop = true }

fun NavController.navigateToNewsList() = navigate(NewsListDestination, SingleTop)

fun NavController.navigateToNewsArticle(slug: String) =
    navigate(NewsArticleDestination(slug), SingleTop)

fun NavGraphBuilder.newsScreens(
    onBack: () -> Unit,
    onArticleClick: (slug: String) -> Unit,
    onSignInClick: () -> Unit,
) {
    composable<NewsListDestination> {
        NewsListRoute(onBackClick = onBack, onArticleClick = onArticleClick)
    }
    composable<NewsArticleDestination> {
        NewsArticleRoute(onBackClick = onBack, onSignInClick = onSignInClick)
    }
}

package com.toeicspace.android.feature.news.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navOptions
import androidx.navigation.toRoute
import com.toeicspace.android.feature.news.presentation.article.NewsArticleRoute
import com.toeicspace.android.feature.news.presentation.dictation.NewsDictationRoute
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

/** Dictation of one article, sentence by sentence (web "Hack não · Nghe chép"). */
@Serializable
data class NewsDictationDestination(
    val slug: String,
) {
    companion object {
        const val ARG_SLUG = "slug"
    }
}

/** Tapping a card twice opens one copy, not a stack of them. */
private val SingleTop = navOptions { launchSingleTop = true }

fun NavController.navigateToNewsList() = navigate(NewsListDestination, SingleTop)

fun NavController.navigateToNewsArticle(slug: String) =
    navigate(NewsArticleDestination(slug), SingleTop)

fun NavController.navigateToNewsDictation(slug: String) =
    navigate(NewsDictationDestination(slug), SingleTop)

/**
 * After signing in: the article the guest left, opened anew as the account reads it. False when
 * no article was open.
 */
fun NavController.returnToNewsArticleAfterSignIn(): Boolean {
    val article =
        try {
            getBackStackEntry<NewsArticleDestination>().toRoute<NewsArticleDestination>()
        } catch (_: IllegalArgumentException) {
            return false
        }
    navigate(article) { popUpTo<NewsArticleDestination> { inclusive = true } }
    return true
}

fun NavGraphBuilder.newsScreens(
    onBack: () -> Unit,
    onLibraryClick: () -> Unit,
    onArticleClick: (slug: String) -> Unit,
    onDictationClick: (slug: String) -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
) {
    composable<NewsListDestination> {
        NewsListRoute(
            onBackClick = onBack,
            onLibraryClick = onLibraryClick,
            onArticleClick = onArticleClick,
        )
    }
    composable<NewsArticleDestination> {
        NewsArticleRoute(
            onBackClick = onBack,
            onLibraryClick = onLibraryClick,
            onSignInClick = onSignInClick,
            onSignUpClick = onSignUpClick,
            onDictationClick = onDictationClick,
        )
    }
    composable<NewsDictationDestination> {
        NewsDictationRoute(onBackClick = onBack, onSignInClick = onSignInClick)
    }
}

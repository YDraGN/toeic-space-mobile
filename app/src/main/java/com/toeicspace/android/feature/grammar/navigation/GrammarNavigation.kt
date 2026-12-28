package com.toeicspace.android.feature.grammar.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navOptions
import com.toeicspace.android.feature.grammar.presentation.comments.GrammarCommentsRoute
import com.toeicspace.android.feature.grammar.presentation.mistakes.GrammarMistakesRoute
import com.toeicspace.android.feature.grammar.presentation.quiz.GrammarQuizRoute
import com.toeicspace.android.feature.grammar.presentation.roadmap.GrammarRoadmapRoute
import com.toeicspace.android.feature.grammar.presentation.topic.GrammarTopicRoute
import kotlinx.serialization.Serializable

/** The roadmap of five stages and 44 topics, opened from the Practice tab. */
@Serializable
data object GrammarRoadmapDestination

/** One topic, opened on [part] ("theory", "vocab" or "exercises"). */
@Serializable
data class GrammarTopicDestination(
    val topic: Int,
    val part: String = "theory",
) {
    companion object {
        const val ARG_TOPIC = "topic"
        const val ARG_PART = "part"
    }
}

/**
 * A round of questions: a topic block ([topic] + [block] `qc-1` / `mt`), a stage test ([stage]) or
 * the mistakes of one unit of the mistake book ([mistakeUnit]).
 */
@Serializable
data class GrammarQuizDestination(
    val topic: Int = 0,
    val block: String = "",
    val stage: String = "",
    val mistakeUnit: String = "",
) {
    companion object {
        const val ARG_TOPIC = "topic"
        const val ARG_BLOCK = "block"
        const val ARG_STAGE = "stage"
        const val ARG_MISTAKE_UNIT = "mistakeUnit"
    }
}

/** The comments on the theory of one topic. */
@Serializable
data class GrammarCommentsDestination(
    val topic: Int,
) {
    companion object {
        const val ARG_TOPIC = "topic"
    }
}

/** "Sổ lỗi": questions still answered wrong, and the most common traps. */
@Serializable
data object GrammarMistakesDestination

private val SingleTop = navOptions { launchSingleTop = true }

fun NavController.navigateToGrammarRoadmap() = navigate(GrammarRoadmapDestination, SingleTop)

fun NavController.navigateToGrammarTopic(
    topic: Int,
    part: String = "theory",
) = navigate(GrammarTopicDestination(topic, part), SingleTop)

/** From the test of a topic to the next one: Back then leads to the roadmap, not to the test. */
fun NavController.navigateToNextGrammarTopic(topic: Int) {
    if (!popBackStack<GrammarTopicDestination>(inclusive = true)) popBackStack()
    navigateToGrammarTopic(topic)
}

/** After signing in: back to the topic the guest left. False when no topic was open. */
fun NavController.returnToGrammarTopicAfterSignIn(): Boolean =
    popBackStack<GrammarTopicDestination>(inclusive = false)

fun NavController.navigateToGrammarQuiz(destination: GrammarQuizDestination) =
    navigate(destination, SingleTop)

fun NavController.navigateToGrammarComments(topic: Int) =
    navigate(GrammarCommentsDestination(topic), SingleTop)

fun NavController.navigateToGrammarMistakes() = navigate(GrammarMistakesDestination, SingleTop)

fun NavGraphBuilder.grammarScreens(
    onBack: () -> Unit,
    onOpenTopic: (topic: Int, part: String) -> Unit,
    onOpenNextTopic: (topic: Int) -> Unit,
    onOpenQuiz: (GrammarQuizDestination) -> Unit,
    onOpenComments: (topic: Int) -> Unit,
    onOpenMistakes: () -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
) {
    composable<GrammarRoadmapDestination> {
        GrammarRoadmapRoute(
            onBackClick = onBack,
            onTopicClick = onOpenTopic,
            onStageTestClick = { onOpenQuiz(GrammarQuizDestination(stage = it)) },
            onMistakesClick = onOpenMistakes,
            onSignInClick = onSignInClick,
        )
    }
    composable<GrammarTopicDestination> {
        GrammarTopicRoute(
            onBackClick = onBack,
            onStartBlock = {
                topic,
                block,
                ->
                onOpenQuiz(GrammarQuizDestination(topic = topic, block = block))
            },
            onCommentsClick = onOpenComments,
            onSignUpClick = onSignUpClick,
            onSignInClick = onSignInClick,
        )
    }
    composable<GrammarCommentsDestination> {
        GrammarCommentsRoute(onBackClick = onBack, onSignInClick = onSignInClick)
    }
    composable<GrammarQuizDestination> {
        GrammarQuizRoute(
            onBackClick = onBack,
            onSignInClick = onSignInClick,
            onNextTopic = onOpenNextTopic,
            onMistakesClick = onOpenMistakes,
        )
    }
    composable<GrammarMistakesDestination> {
        GrammarMistakesRoute(
            onBackClick = onBack,
            onPracticeUnit = { onOpenQuiz(GrammarQuizDestination(mistakeUnit = it)) },
            onSignInClick = onSignInClick,
            onSignUpClick = onSignUpClick,
        )
    }
}

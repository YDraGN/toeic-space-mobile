package com.toeicspace.android.ui

import androidx.navigation.NavController
import com.toeicspace.android.core.ui.components.BottomNavTab
import com.toeicspace.android.feature.course.navigation.navigateToCourseDetail
import com.toeicspace.android.feature.dictation.navigation.navigateToDictation
import com.toeicspace.android.feature.dictation.navigation.navigateToDictationStage
import com.toeicspace.android.feature.enrollment.navigation.navigateToMyCourses
import com.toeicspace.android.feature.exam.navigation.navigateToExamHome
import com.toeicspace.android.feature.exam.navigation.navigateToExamSet
import com.toeicspace.android.feature.exam.navigation.navigateToExamTest
import com.toeicspace.android.feature.grammar.navigation.navigateToGrammarRoadmap
import com.toeicspace.android.feature.grammar.navigation.navigateToGrammarTopic
import com.toeicspace.android.feature.lesson.navigation.navigateToLesson
import com.toeicspace.android.feature.main.navigation.returnToMainTab
import com.toeicspace.android.feature.news.navigation.navigateToNewsArticle
import com.toeicspace.android.feature.news.navigation.navigateToNewsList
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.domain.StudyKind
import com.toeicspace.android.feature.video.navigation.navigateToVideoCatalog
import com.toeicspace.android.feature.video.navigation.navigateToVideoWatch
import com.toeicspace.android.feature.vocabulary.domain.ReviewSource
import com.toeicspace.android.feature.vocabulary.navigation.VocabularySetDestination
import com.toeicspace.android.feature.vocabulary.navigation.navigateToReviewSession

/**
 * Opens a lesson chosen for a reminder or the timer. The page of its kind goes underneath: Back
 * leads there, the lesson opens anew even over another one of its kind, and it is all that opens
 * when the next lesson is not known. A lesson that is gone or needs signing in says so itself.
 */
internal fun NavController.openStudyContent(content: StudyContent) {
    val isKnown = !content.isNext
    when (content.kind) {
        StudyKind.DICTATION -> {
            navigateToDictation()
            val level = content.group.toIntOrNull()
            val courseId = content.id.toIntOrNull()
            if (isKnown && level != null && courseId != null) {
                navigateToDictationStage(level, content.order, courseId)
            }
        }
        StudyKind.NEWS -> {
            navigateToNewsList()
            if (isKnown) navigateToNewsArticle(content.id)
        }
        StudyKind.GRAMMAR -> {
            navigateToGrammarRoadmap()
            content.id.toIntOrNull()?.let { navigateToGrammarTopic(it) }
        }
        // Its home is a tab of the shell, so nothing goes underneath.
        StudyKind.VOCABULARY ->
            when {
                content.isDueWords -> navigateToReviewSession(ReviewSource.DUE)
                isKnown -> navigate(VocabularySetDestination(content.id))
                else -> returnToMainTab(BottomNavTab.VOCABULARY)
            }
        StudyKind.VIDEO -> {
            navigateToVideoCatalog()
            if (isKnown) navigateToVideoWatch(content.id, content.title)
        }
        StudyKind.PART -> {
            navigateToExamHome()
            if (isKnown) navigateToExamSet(content.id)
        }
        StudyKind.EXAM -> {
            navigateToExamHome()
            if (isKnown) navigateToExamTest(content.id)
        }
        StudyKind.COURSE ->
            if (isKnown) {
                navigateToCourseDetail(content.group)
                navigateToLesson(content.group, content.id, preview = false)
            } else {
                navigateToMyCourses()
            }
    }
}

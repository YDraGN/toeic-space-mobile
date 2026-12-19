package com.toeicspace.android.feature.exam.navigation

import androidx.navigation.NavController

/**
 * What the practice home needs from the root graph, as one value so the shell threads a single
 * parameter (`MainRoute` → `MainShell` → the Practice tab) instead of one per callback.
 */
data class ExamEntry(
    /** Practice hub card: opens the full-screen practice home. */
    val onHomeClick: () -> Unit = {},
    val onTestClick: (testId: String) -> Unit = {},
    val onSetClick: (setId: String) -> Unit = {},
    /** History row: a completed attempt opens its result, an in-progress one the exam paper. */
    val onAttemptClick: (attemptId: String, completed: Boolean) -> Unit = { _, _ -> },
)

fun NavController.examEntry(): ExamEntry =
    ExamEntry(
        onHomeClick = ::navigateToExamHome,
        onTestClick = ::navigateToExamTest,
        onSetClick = ::navigateToExamSet,
        onAttemptClick = {
            id,
            completed,
            ->
            if (completed) navigateToExamResult(id) else navigateToExamPlayer(id)
        },
    )

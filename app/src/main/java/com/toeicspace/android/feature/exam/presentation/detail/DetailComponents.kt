package com.toeicspace.android.feature.exam.presentation.detail

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.feature.exam.presentation.components.examHeadingStyle
import com.toeicspace.android.feature.exam.presentation.examSnackbarRes

/** A titled sheet of the detail pages. */
@Composable
internal fun DetailSheet(
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    ToeicCard(modifier = modifier.fillMaxWidth()) {
        Text(text = title, style = examHeadingStyle())
        body?.let {
            Text(text = it, style = MaterialTheme.typography.bodyMedium, color = OceanicInk)
        }
        content()
    }
}

/** Shows [error] once in the snackbar, then reports it shown. */
@Composable
internal fun ErrorSnackbar(
    error: AppError?,
    snackbarHostState: SnackbarHostState,
    onShown: () -> Unit,
) {
    val text = error?.let { stringResource(it.examSnackbarRes()) }
    LaunchedEffect(error) {
        if (text != null) {
            onShown()
            snackbarHostState.showSnackbar(text)
        }
    }
}

/** Calls [onOpen] once for a one-shot attempt id. */
@Composable
internal fun OpenAttemptEffect(
    attemptId: String?,
    onOpen: (String) -> Unit,
    onHandled: () -> Unit,
) {
    LaunchedEffect(attemptId) {
        if (attemptId != null) {
            onHandled()
            onOpen(attemptId)
        }
    }
}

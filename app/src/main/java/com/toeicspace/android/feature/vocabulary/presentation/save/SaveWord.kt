package com.toeicspace.android.feature.vocabulary.presentation.save

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.SignInRequiredSheet
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.feature.vocabulary.domain.LookedUpWord
import com.toeicspace.android.feature.vocabulary.domain.WordOrigin
import com.toeicspace.android.feature.vocabulary.domain.WordSaveState

/** The save buttons of a page that shows meanings: what was saved on it, and how to save more. */
data class WordBook(
    val saves: Map<String, WordSaveState> = emptyMap(),
    val onSave: (LookedUpWord) -> Unit = {},
) {
    fun stateOf(word: String): WordSaveState = saves[wordKey(word)] ?: WordSaveState.IDLE
}

/** Set by [WordBookHost]; without one, as in previews, the buttons do nothing. */
val LocalWordBook = compositionLocalOf { WordBook() }

/**
 * Lets every [SaveWordButton] in [content] put its word into the word book as one from [origin].
 * A guest who taps one is asked to sign in.
 */
@Composable
internal fun WordBookHost(
    origin: WordOrigin,
    onSignUpClick: () -> Unit,
    onSignInClick: () -> Unit,
    viewModel: WordBookViewModel = hiltViewModel(),
    content: @Composable () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val book = WordBook(saves = state.saves, onSave = { viewModel.onSave(it, origin) })
    CompositionLocalProvider(LocalWordBook provides book, content = content)
    if (state.isAskingToSignIn) {
        SaveWordSignInSheet(
            onSignUpClick = onSignUpClick,
            onSignInClick = onSignInClick,
            onDismiss = viewModel::onSignInAnswered,
        )
    }
}

/** "Đăng nhập để lưu từ"; it closes before it leads anywhere. */
@Composable
internal fun SaveWordSignInSheet(
    onSignUpClick: () -> Unit,
    onSignInClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    SignInRequiredSheet(
        title = stringResource(R.string.vocab_title_sign_in_to_save),
        body = stringResource(R.string.library_body_sign_in),
        onSignUpClick = {
            onDismiss()
            onSignUpClick()
        },
        onSignInClick = {
            onDismiss()
            onSignInClick()
        },
        onDismiss = onDismiss,
    )
}

/** The bookmark of a word on a page inside [WordBookHost]. Taking a word out is done in the book. */
@Composable
internal fun SaveWordButton(
    word: LookedUpWord,
    modifier: Modifier = Modifier,
) {
    val book = LocalWordBook.current
    val save = book.stateOf(word.word)
    if (save == WordSaveState.SAVED) {
        SavedWordIcon(modifier = modifier, headword = word.word)
    } else {
        SaveWordButton(
            headword = word.word,
            isSaved = false,
            onClick = { book.onSave(word) },
            enabled = save != WordSaveState.SAVING,
            modifier = modifier,
        )
    }
}

@Composable
private fun SavedWordIcon(
    headword: String,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = {}, enabled = false, modifier = modifier) {
        Icon(
            painter = painterResource(R.drawable.ic_bookmark_filled),
            contentDescription = stringResource(R.string.library_cd_saved, headword),
            tint = AccentBlue,
        )
    }
}

/** A bookmark, filled once the word is in the learner's word book. */
@Composable
internal fun SaveWordButton(
    headword: String,
    isSaved: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    IconButton(onClick = onClick, enabled = enabled, modifier = modifier) {
        Icon(
            painter =
                painterResource(
                    if (isSaved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark,
                ),
            contentDescription =
                stringResource(
                    if (isSaved) R.string.library_cd_unsave else R.string.library_cd_save,
                    headword,
                ),
            tint = AccentBlue,
        )
    }
}

/** Under the words of a card or sheet, when one of [words] could not be saved. */
@Composable
internal fun SaveWordFailedNote(
    words: List<String>,
    modifier: Modifier = Modifier,
) {
    val book = LocalWordBook.current
    if (words.none { book.stateOf(it) == WordSaveState.FAILED }) return
    Text(
        text = stringResource(R.string.library_msg_save_failed),
        style = AppTextStyles.Caption,
        color = MaterialTheme.colorScheme.error,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

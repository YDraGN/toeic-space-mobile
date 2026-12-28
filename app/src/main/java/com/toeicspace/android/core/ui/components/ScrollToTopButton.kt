package com.toeicspace.android.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.theme.Spacing
import kotlinx.coroutines.launch

/** The key shows once this many rows have left the screen. */
private const val ROWS_BEFORE_SHOWN = 2

/** From further down than this the list jumps here first, so the way up stays short. */
private const val GLIDE_ROWS = 12

/**
 * A floating key over the end corner of a long list; a tap brings the list back to its top. Put it
 * after the list in the same Box, so bars below the Box never lie under it. It keeps clear of the
 * system navigation bar by itself where the page has not done so already. [showsAtOnce] brings it up
 * with the first scroll, for a list that may be too short to lose two rows.
 */
@Composable
fun BoxScope.ScrollToTopButton(
    state: LazyListState,
    modifier: Modifier = Modifier,
    showsAtOnce: Boolean = false,
) {
    val isShown by remember(state, showsAtOnce) {
        derivedStateOf {
            if (showsAtOnce) {
                state.canScrollBackward
            } else {
                state.firstVisibleItemIndex >= ROWS_BEFORE_SHOWN
            }
        }
    }
    ScrollToTopKey(
        isShown = isShown,
        onScroll = {
            if (state.firstVisibleItemIndex > GLIDE_ROWS) state.scrollToItem(GLIDE_ROWS)
            state.animateScrollToItem(0)
        },
        modifier = modifier.align(Alignment.BottomEnd),
    )
}

/** The same key over a grid. */
@Composable
fun BoxScope.ScrollToTopButton(
    state: LazyGridState,
    modifier: Modifier = Modifier,
) {
    val isShown by remember(state) {
        derivedStateOf { state.firstVisibleItemIndex >= ROWS_BEFORE_SHOWN }
    }
    ScrollToTopKey(
        isShown = isShown,
        onScroll = {
            if (state.firstVisibleItemIndex > GLIDE_ROWS) state.scrollToItem(GLIDE_ROWS)
            state.animateScrollToItem(0)
        },
        modifier = modifier.align(Alignment.BottomEnd),
    )
}

@Composable
private fun ScrollToTopKey(
    isShown: Boolean,
    onScroll: suspend () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    AnimatedVisibility(
        visible = isShown,
        modifier = modifier.navigationBarsPadding().padding(Spacing.smd),
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut(),
    ) {
        ToeicIconButton(
            onClick = { scope.launch { onScroll() } },
            contentDescription = stringResource(R.string.common_cd_scroll_to_top),
            modifier = Modifier.testTag(TestTags.SCROLL_TO_TOP),
        ) {
            Icon(painter = painterResource(R.drawable.ic_arrow_up), contentDescription = null)
        }
    }
}

@ThemePreviews
@Composable
private fun ScrollToTopButtonPreview() {
    PreviewTheme {
        Box(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            ScrollToTopKey(
                isShown = true,
                onScroll = {},
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }
}

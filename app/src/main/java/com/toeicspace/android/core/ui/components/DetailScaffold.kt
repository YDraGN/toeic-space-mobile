package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.theme.Spacing

private val DetailMaxWidth = 600.dp

/**
 * Full-screen page opened from the shell, such as Account info: back button and title on a painted
 * [scene], a scrolling column on the sheet below and room for a snackbar. A page that puts panes
 * side by side on wide windows sets a larger [maxWidth].
 */
@Composable
fun DetailScaffold(
    title: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    scene: ToeicScene = ToeicScene.IGLOO,
    snackbarHostState: SnackbarHostState? = null,
    compact: Boolean = false,
    maxWidth: Dp = DetailMaxWidth,
    itemSpacing: Dp = Spacing.lg,
    bottomBar: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = bottomBar,
        snackbarHost = { snackbarHostState?.let { ToeicSnackbarHost(hostState = it) } },
        // The scene draws behind the status bar; the page below handles the other insets.
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom),
    ) { innerPadding ->
        ToeicScenePage(
            scene = scene,
            compact = compact,
            header = { SceneTopBar(title = title, onBackClick = onBackClick, actions = actions) },
            // The app draws edge to edge, so adjustResize does not shrink the window. safeDrawing
            // counts the keyboard, which keeps the end of a form (its buttons) within reach.
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        ) {
            Column(
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = maxWidth)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Spacing.md, vertical = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(itemSpacing),
                content = content,
            )
        }
    }
}

@ScreenPreviews
@Composable
private fun DetailScaffoldPreview() {
    PreviewTheme {
        DetailScaffold(title = "Sửa hồ sơ", onBackClick = {}) {
            ToeicCard(modifier = Modifier.fillMaxWidth()) {
                Text(text = "Thông tin cá nhân", style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}

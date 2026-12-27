package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.LocalToeicColors

private const val DARK_SCRIM = 0.45f

/** White lettering for text that stands on the water itself. */
val OnSea = Color.White
val OnSeaHalo = Color(0xFF0A1F44)

/** The bottom of the sea behind everything that comes before the app: loading, intro, sign in. */
@Composable
fun DeepSeaPage(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalToeicColors.current
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.img_scene_deep_sea),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.BottomCenter,
            modifier = Modifier.matchParentSize(),
        )
        if (colors.isDark) {
            Box(Modifier.matchParentSize().background(colors.page.copy(alpha = DARK_SCRIM)))
        }
        content()
    }
}

@ScreenPreviews
@Composable
private fun DeepSeaPagePreview() {
    PreviewTheme {
        DeepSeaPage {
            HaloText(
                text = "Đăng nhập",
                color = OnSea,
                haloColor = OnSeaHalo,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

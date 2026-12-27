package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.hardShadow

private const val TILE_RADIUS = 0.3f
private const val TILE_PADDING = 0.17f
private const val TILE_LOGO = 0.7f

@Composable
fun BrandLogo(
    modifier: Modifier = Modifier,
    height: Dp = 36.dp,
) {
    Image(
        painter =
            painterResource(
                id =
                    if (LocalToeicColors.current.isDark) {
                        R.drawable.ic_brand_logo_dark
                    } else {
                        R.drawable.ic_brand_logo
                    },
            ),
        contentDescription = stringResource(id = R.string.common_cd_logo),
        modifier = modifier.height(height),
        contentScale = ContentScale.Fit,
    )
}

/** The logo on a card with a lip, for pages with a painted background. */
@Composable
fun BrandLogoTile(
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
) {
    val colors = LocalToeicColors.current
    val shape = RoundedCornerShape(height * TILE_RADIUS)
    Box(
        modifier =
            modifier
                .height(height)
                .hardShadow(
                    shape = shape,
                    offsetX = 0.dp,
                    offsetY = SmallKeyLip,
                    color = colors.buttonShadow,
                ).background(colors.card, shape)
                .border(Dimens.strokeThin, colors.line, shape)
                .padding(horizontal = height * TILE_PADDING),
        contentAlignment = Alignment.Center,
    ) {
        BrandLogo(height = height * TILE_LOGO)
    }
}

@ThemePreviews
@Composable
private fun BrandLogoPreview() {
    PreviewTheme {
        Box(modifier = Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.smd)) {
            BrandLogo()
        }
    }
}

package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.Spacing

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

@ThemePreviews
@Composable
private fun BrandLogoPreview() {
    PreviewTheme {
        Box(modifier = Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.smd)) {
            BrandLogo()
        }
    }
}

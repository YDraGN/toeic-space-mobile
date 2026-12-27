package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.AvatarBrush
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.Spacing

private const val MASCOT_FRACTION = 0.9f
private const val ICON_FRACTION = 0.55f

/**
 * Round avatar. A member without a photo gets Oysteic on a pearly wash; a guest gets the account
 * icon. [imageUrl] is loaded over the mascot, so the mascot stays visible while it loads and when
 * it fails (offline, deleted file). Without [onClick] it is only a picture.
 */
@Composable
fun UserAvatar(
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    imageUrl: String? = null,
    isGuest: Boolean = false,
    size: Dp = 48.dp,
) {
    val colors = LocalToeicColors.current
    Box(
        modifier =
            modifier
                .size(size)
                .clip(CircleShape)
                .then(
                    if (isGuest) {
                        Modifier.background(colors.card)
                    } else {
                        Modifier.background(AvatarBrush)
                    },
                ).then(
                    if (onClick != null) {
                        Modifier.clickable(role = Role.Button, onClick = onClick)
                    } else {
                        Modifier
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        val defaultDescription =
            if (imageUrl == null) stringResource(id = R.string.common_cd_default_avatar) else null
        if (isGuest) {
            Icon(
                painter = painterResource(id = R.drawable.ic_account),
                contentDescription = defaultDescription,
                tint = colors.ink,
                modifier = Modifier.size(size * ICON_FRACTION),
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.oy2_joy),
                contentDescription = defaultDescription,
                modifier = Modifier.size(size * MASCOT_FRACTION),
            )
        }
        if (imageUrl != null) {
            AsyncImage(
                model = imageUrl,
                contentDescription = stringResource(id = R.string.common_cd_avatar),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // Last, so a photo does not cover the outline.
        Box(
            modifier = Modifier.fillMaxSize().border(Dimens.strokeThin, colors.line, CircleShape),
        )
    }
}

@ThemePreviews
@Composable
private fun UserAvatarPreview() {
    PreviewTheme {
        Row(
            modifier = Modifier.padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UserAvatar(onClick = {})
            UserAvatar(onClick = {}, isGuest = true)
            UserAvatar(onClick = {}, size = 84.dp)
        }
    }
}

package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.AlertBadge
import com.toeicspace.android.core.ui.theme.BrandDiagonalBrush
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.Spacing

private const val MAX_BADGE_COUNT = 99
private val KeyShape = RoundedCornerShape(14.dp)
private val BadgeMinSize = 20.dp
private val DotSize = 14.dp

/**
 * Square icon key with an optional dot or count badge on its corner. [fill] replaces the plain card
 * under the icon, which turns white; it has to be dark enough for that.
 */
@Composable
fun ToeicIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasBadge: Boolean = false,
    badgeCount: Int? = null,
    enabled: Boolean = true,
    isSelected: Boolean = false,
    fill: Brush? = BrandDiagonalBrush.takeIf { isSelected },
    contentDescription: String? = null,
    icon: @Composable () -> Unit,
) {
    val colors = LocalToeicColors.current
    // The outer box keeps room for the lip and the badge around the 44dp key.
    Box(modifier = modifier.size(Spacing.xxl), contentAlignment = Alignment.Center) {
        Box(modifier = Modifier.size(Dimens.smallKeySize)) {
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .gameKey(
                            onClick = onClick,
                            shape = KeyShape,
                            background = fill ?: SolidColor(colors.card),
                            borderColor = colors.line,
                            lipColor = colors.buttonShadow,
                            enabled = enabled,
                            lip = SmallKeyLip,
                        ).semantics {
                            if (contentDescription != null) {
                                this.contentDescription = contentDescription
                            }
                        },
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides if (fill != null) OnHero else colors.ink,
                ) {
                    Box(
                        modifier = Modifier.size(Dimens.iconSm),
                        contentAlignment = Alignment.Center,
                    ) {
                        icon()
                    }
                }
            }
            IconBadge(hasBadge = hasBadge, badgeCount = badgeCount)
        }
    }
}

@Composable
private fun BoxScope.IconBadge(
    hasBadge: Boolean,
    badgeCount: Int?,
) {
    val line = LocalToeicColors.current.line
    val badgeModifier = Modifier.align(Alignment.TopEnd).offset(x = 7.dp, y = (-7).dp)
    if (badgeCount != null && badgeCount > 0) {
        Box(
            modifier =
                badgeModifier
                    .defaultMinSize(minWidth = BadgeMinSize, minHeight = BadgeMinSize)
                    .background(AlertBadge, CircleShape)
                    .border(Dimens.strokeThin, line, CircleShape)
                    .padding(horizontal = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (badgeCount > MAX_BADGE_COUNT) "$MAX_BADGE_COUNT+" else "$badgeCount",
                style = MaterialTheme.typography.labelSmall,
                color = OnHero,
            )
        }
    } else if (hasBadge) {
        Box(
            modifier =
                badgeModifier
                    .size(DotSize)
                    .background(AlertBadge, CircleShape)
                    .border(Dimens.strokeThin, line, CircleShape),
        )
    }
}

@ThemePreviews
@Composable
private fun ToeicIconButtonPreview() {
    PreviewTheme {
        Row(
            modifier = Modifier.padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            ToeicIconButton(
                onClick = {},
                hasBadge = true,
                contentDescription = stringResource(id = R.string.common_cd_notifications),
            ) {
                Icon(painter = painterResource(id = R.drawable.ic_bell), contentDescription = null)
            }
            ToeicIconButton(onClick = {}, badgeCount = 5, isSelected = true) {
                Icon(painter = painterResource(id = R.drawable.ic_bell), contentDescription = null)
            }
            ToeicIconButton(onClick = {}, enabled = false) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_search),
                    contentDescription = null,
                )
            }
        }
    }
}

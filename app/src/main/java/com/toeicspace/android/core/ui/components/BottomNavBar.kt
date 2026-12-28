package com.toeicspace.android.core.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.BrandDiagonalBrush
import com.toeicspace.android.core.ui.theme.BrandGradientBrush
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.hardShadow

private val BarShape = RoundedCornerShape(24.dp)
private val BarMinHeight = 70.dp
private val BarLip = 5.dp
private val PillWidth = 50.dp
private val PillHeight = 30.dp
private val TabIconSize = 21.dp
private val TabAvatarSize = 28.dp
private val RaisedSize = 62.dp
private val RaisedIconSize = 28.dp

enum class BottomNavTab(
    @get:StringRes val labelRes: Int,
    @get:DrawableRes val iconRes: Int,
) {
    HOME(R.string.common_label_tab_home, R.drawable.ic_home),
    VOCABULARY(R.string.common_label_tab_vocabulary, R.drawable.ic_vocabulary),
    PRACTICE(R.string.common_label_tab_practice, R.drawable.ic_book_open),
    CLASSES(R.string.common_label_tab_classes, R.drawable.ic_graduation_cap),
    PROFILE(R.string.common_label_tab_profile, R.drawable.ic_account),
}

/**
 * The bar of the five tabs, with Practice raised in the middle. A member's Profile tab shows
 * their avatar ([avatarUrl], or Oysteic without one); a guest's shows the account icon.
 */
@Composable
fun BottomNavBar(
    selectedTab: BottomNavTab,
    onTabSelected: (BottomNavTab) -> Unit,
    modifier: Modifier = Modifier,
    isGuest: Boolean = false,
    avatarUrl: String? = null,
) {
    val colors = LocalToeicColors.current
    // The bar is a layer of its own: a border on the row itself would be drawn over the raised key.
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.smd)
                .padding(top = Spacing.xs, bottom = Spacing.smd),
    ) {
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .hardShadow(
                        shape = BarShape,
                        offsetX = 0.dp,
                        offsetY = BarLip,
                        color = colors.buttonShadow,
                    ).background(colors.card, BarShape)
                    .border(Dimens.strokeThin, colors.line, BarShape),
        )
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = BarMinHeight)
                    .padding(horizontal = Spacing.xs, vertical = Spacing.sm)
                    .selectableGroup(),
            verticalAlignment = Alignment.Bottom,
        ) {
            BottomNavTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                TabItem(
                    tab = tab,
                    isSelected = isSelected,
                    onClick = { onTabSelected(tab) },
                    modifier = Modifier.weight(1f),
                ) {
                    when {
                        tab == BottomNavTab.PRACTICE ->
                            RaisedKey(tab = tab, isSelected = isSelected)
                        tab == BottomNavTab.PROFILE && !isGuest ->
                            ProfileMark(avatarUrl = avatarUrl, isSelected = isSelected)
                        else -> TabPill(tab = tab, isSelected = isSelected)
                    }
                }
            }
        }
    }
}

/** [mark] over the tab's label. */
@Composable
private fun TabItem(
    tab: BottomNavTab,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    mark: @Composable () -> Unit,
) {
    val colors = LocalToeicColors.current
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent else colors.inkSoft,
        animationSpec = tween(durationMillis = 200),
        label = "TabContentColor",
    )
    Column(
        modifier =
            modifier.selectable(
                selected = isSelected,
                onClick = onClick,
                role = Role.Tab,
                interactionSource = null,
                indication = null,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TabLabelGap),
    ) {
        mark()
        Text(
            text = stringResource(id = tab.labelRes),
            color = contentColor,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val TabLabelGap = 3.dp

@Composable
private fun TabPill(
    tab: BottomNavTab,
    isSelected: Boolean,
) {
    val pillScale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.5f,
        animationSpec =
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
        label = "PillScale",
    )
    Box(
        modifier = Modifier.size(width = PillWidth, height = PillHeight),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            scaleX = pillScale
                            scaleY = pillScale
                        }.background(brush = BrandGradientBrush, shape = PillShape),
            )
        }
        // The label below already names the tab, so the icon is decorative.
        Icon(
            painter = painterResource(id = tab.iconRes),
            contentDescription = null,
            tint = if (isSelected) OnHero else LocalToeicColors.current.inkSoft,
            modifier = Modifier.size(TabIconSize),
        )
    }
}

/** The round middle key. It keeps the height of a [TabPill] in the row and draws past the bar. */
@Composable
private fun RaisedKey(
    tab: BottomNavTab,
    isSelected: Boolean,
) {
    val colors = LocalToeicColors.current
    Box(
        modifier = Modifier.size(width = RaisedSize, height = PillHeight),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier =
                Modifier
                    .wrapContentHeight(align = Alignment.Bottom, unbounded = true)
                    .size(RaisedSize)
                    .hardShadow(
                        shape = CircleShape,
                        offsetX = 0.dp,
                        offsetY = ButtonLip,
                        color = colors.buttonShadow,
                    ).background(
                        brush =
                            if (isSelected) {
                                BrandDiagonalBrush
                            } else {
                                SolidColor(colors.sky.container)
                            },
                        shape = CircleShape,
                    ).border(Dimens.strokeThin, colors.line, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(id = tab.iconRes),
                contentDescription = null,
                tint = if (isSelected) OnHero else colors.sky.content,
                modifier = Modifier.size(RaisedIconSize),
            )
        }
    }
}

@Composable
private fun ProfileMark(
    avatarUrl: String?,
    isSelected: Boolean,
) {
    Box(
        modifier =
            Modifier
                .size(width = PillWidth, height = PillHeight)
                .then(
                    if (isSelected) {
                        Modifier.background(BrandGradientBrush, PillShape)
                    } else {
                        Modifier
                    },
                ).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        UserAvatar(onClick = null, imageUrl = avatarUrl, size = TabAvatarSize)
    }
}

@ThemePreviews
@Composable
private fun BottomNavBarPreview() {
    var selectedTab by remember { mutableStateOf(BottomNavTab.HOME) }
    PreviewTheme {
        BottomNavBar(
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            modifier = Modifier.padding(top = Spacing.lg),
        )
    }
}

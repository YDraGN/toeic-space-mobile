package com.toeicspace.android.core.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.components.pageBackground
import com.toeicspace.android.core.ui.theme.BrandGradientBrush
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.hardShadow

private val CollapsedWidth = 96.dp
private val ExpandedWidth = 232.dp

/** Collapsed items: a roomy rounded square, bigger than the phone's bottom bar droplet. */
private val IndicatorWidth = 64.dp
private val IndicatorHeight = 44.dp
private val IndicatorShape = RoundedCornerShape(15.dp)
private val ItemIconSize = 24.dp
private val LogoTileHeight = 44.dp

private val ExpandedItemHeight = 52.dp
private val ExpandedItemShape = RoundedCornerShape(15.dp)
private val OpenRailLabel = R.string.common_cd_open_navigation
private val CloseRailLabel = R.string.common_cd_close_navigation

/** Profile sits at the foot of the rail, so the rail lists the other tabs. */
private val RailTabs = BottomNavTab.entries - BottomNavTab.PROFILE

/** How much of the page color lies over the island in the dark theme. */
private const val NIGHT_SHADE = 0.6f

/** The selected look of the bottom bar: the primary gradient, with white content on it. */
internal fun Modifier.selectedDroplet(
    isSelected: Boolean,
    shape: Shape,
): Modifier =
    if (isSelected) {
        background(BrandGradientBrush, shape)
    } else {
        this
    }

/**
 * Side navigation for windows at least 600dp wide.
 *
 * It stands on the painted island of the home page. Collapsed it shows big icons, the selected one
 * on the same gradient as the phone's bottom bar; expanded with [onMenuClick] it has full-width rows. [account] is drawn at the
 * foot and takes the place of the Profile tab, so it should open Profile when tapped.
 */
@Composable
fun ToeicNavigationRail(
    selectedTab: BottomNavTab,
    onTabSelected: (BottomNavTab) -> Unit,
    expanded: Boolean,
    modifier: Modifier = Modifier,
    onMenuClick: () -> Unit = {},
    account: @Composable (expanded: Boolean) -> Unit = {},
) {
    val width by animateDpAsState(
        targetValue = if (expanded) ExpandedWidth else CollapsedWidth,
        animationSpec = tween(durationMillis = 300),
        label = "RailWidth",
    )
    val line = CardBorder
    Box(
        modifier =
            modifier
                .fillMaxHeight()
                .width(width)
                .then(if (expanded) Modifier.hardShadow(RectangleShape) else Modifier)
                .clipToBounds()
                .drawWithContent {
                    drawContent()
                    // A line on the content side; the other edges are the screen's.
                    val stroke = Dimens.strokeThin.toPx()
                    drawLine(
                        color = line,
                        start = Offset(size.width - stroke / 2, 0f),
                        end = Offset(size.width - stroke / 2, size.height),
                        strokeWidth = stroke,
                    )
                },
    ) {
        SceneImage(scene = ToeicScene.LIGHTHOUSE_MORNING, modifier = Modifier.matchParentSize())
        if (LocalToeicColors.current.isDark) {
            Box(Modifier.matchParentSize().background(CardSurface.copy(alpha = NIGHT_SHADE)))
        }
        RailItems(selectedTab, onTabSelected, expanded, onMenuClick, account)
    }
}

@Composable
private fun RailItems(
    selectedTab: BottomNavTab,
    onTabSelected: (BottomNavTab) -> Unit,
    expanded: Boolean,
    onMenuClick: () -> Unit,
    account: @Composable (expanded: Boolean) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(
                    // Collapsed labels get almost the whole width, so "Trang chủ" in bold still fits.
                    horizontal = if (expanded) Spacing.smd else Spacing.xs,
                    vertical = Spacing.md,
                ),
        horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally,
    ) {
        NavigationMenuButton(expanded = expanded, onClick = onMenuClick)
        Spacer(modifier = Modifier.height(Spacing.md))
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(if (expanded) Spacing.xs else Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RailTabs.forEach { tab ->
                if (expanded) {
                    ExpandedRailItem(
                        tab = tab,
                        isSelected = tab == selectedTab,
                        onClick = { onTabSelected(tab) },
                    )
                } else {
                    CollapsedRailItem(
                        tab = tab,
                        isSelected = tab == selectedTab,
                        onClick = { onTabSelected(tab) },
                    )
                }
            }
        }
        account(expanded)
    }
}

@Composable
private fun CollapsedRailItem(
    tab: BottomNavTab,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier.selectable(
                selected = isSelected,
                onClick = onClick,
                role = Role.Tab,
                // The square default ripple fights the rounded indicator; the fill is feedback enough.
                interactionSource = null,
                indication = null,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Box(
            modifier =
                Modifier
                    .size(width = IndicatorWidth, height = IndicatorHeight)
                    .selectedDroplet(isSelected, IndicatorShape),
            contentAlignment = Alignment.Center,
        ) {
            // The label below already names the tab, so the icon is decorative.
            Icon(
                painter = painterResource(id = tab.iconRes),
                contentDescription = null,
                tint = if (isSelected) OnHero else OceanicInk,
                modifier = Modifier.size(ItemIconSize),
            )
        }
        HaloText(
            text = stringResource(id = tab.labelRes),
            style =
                MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                ),
            maxLines = 1,
        )
    }
}

@Composable
private fun ExpandedRailItem(
    tab: BottomNavTab,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = if (isSelected) OnHero else OceanicInk
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = ExpandedItemHeight)
                .selectedDroplet(
                    isSelected,
                    ExpandedItemShape,
                ).selectable(
                    selected = isSelected,
                    onClick = onClick,
                    role = Role.Tab,
                    // The square default ripple fights the rounded indicator; the fill is feedback enough.
                    interactionSource = null,
                    indication = null,
                ).padding(horizontal = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(id = tab.iconRes),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(ItemIconSize),
        )
        Text(
            text = stringResource(id = tab.labelRes),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@ThemePreviews
@Composable
private fun ToeicNavigationRailCollapsedPreview() {
    PreviewTheme {
        Box(modifier = Modifier.pageBackground()) {
            ToeicNavigationRail(
                selectedTab = BottomNavTab.HOME,
                onTabSelected = {},
                expanded = false,
            )
        }
    }
}

@ThemePreviews
@Composable
private fun ToeicNavigationRailExpandedPreview() {
    PreviewTheme {
        Box(modifier = Modifier.pageBackground()) {
            ToeicNavigationRail(
                selectedTab = BottomNavTab.CLASSES,
                onTabSelected = {},
                expanded = true,
            )
        }
    }
}

/** The ☰ key at the head of the rail; it opens the rail over the page and folds it again. */
@Composable
private fun NavigationMenuButton(
    expanded: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = if (expanded) Modifier.fillMaxWidth() else Modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (expanded) BrandLogoTile(height = LogoTileHeight)
        ToeicIconButton(
            onClick = onClick,
            contentDescription =
                stringResource(id = if (expanded) CloseRailLabel else OpenRailLabel),
        ) {
            Icon(painter = painterResource(id = R.drawable.ic_menu), contentDescription = null)
        }
    }
}

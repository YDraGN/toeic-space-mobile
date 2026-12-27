package com.toeicspace.android.core.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.BrandGradientBrush
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.hardShadow

internal val BarShape = RoundedCornerShape(24.dp)
private val BarMinHeight = 70.dp
private val BarLip = 5.dp

enum class BottomNavTab(
    @get:StringRes val labelRes: Int,
    @get:DrawableRes val iconRes: Int,
) {
    HOME(R.string.common_label_tab_home, R.drawable.ic_home),
    EXPLORE(R.string.common_label_tab_explore, R.drawable.ic_explore),
    PRACTICE(R.string.common_label_tab_practice, R.drawable.ic_practice),
    VOCABULARY(R.string.common_label_tab_vocabulary, R.drawable.ic_vocabulary),
    PROFILE(R.string.common_label_tab_profile, R.drawable.ic_account),
}

@Composable
fun BottomNavBar(
    selectedTab: BottomNavTab,
    onTabSelected: (BottomNavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.smd, vertical = Spacing.sm)
                .hardShadow(
                    shape = BarShape,
                    offsetX = 0.dp,
                    offsetY = BarLip,
                    color = LocalToeicColors.current.buttonShadow,
                ).heightIn(min = BarMinHeight),
        shape = BarShape,
        color = CardSurface,
        border = BorderStroke(Dimens.strokeThin, CardBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.xs, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomNavTab.entries.forEach { tab ->
                TabItem(
                    tab = tab,
                    isSelected = tab == selectedTab,
                    onClick = { onTabSelected(tab) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Icon over label, the item of the bottom bar and of the collapsed rail. */
@Composable
internal fun TabItem(
    tab: BottomNavTab,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.12f else 1f,
        animationSpec =
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        label = "TabIconScale",
    )
    val dropletScale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.5f,
        animationSpec =
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
        label = "DropletScale",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) AccentBlue else InkSoft,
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
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(width = 52.dp, height = 30.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (isSelected) {
                Box(
                    modifier =
                        Modifier
                            .size(width = 52.dp, height = 30.dp)
                            .graphicsLayer {
                                scaleX = dropletScale
                                scaleY = dropletScale
                            }.background(
                                brush = BrandGradientBrush,
                                shape = PillShape,
                            ),
                )
            }

            // The label below already describes the tab, so the icon is decorative.
            Icon(
                painter = painterResource(id = tab.iconRes),
                contentDescription = null,
                // On the gradient pill the icon turns white, like the label of a primary button.
                tint = if (isSelected) OnHero else contentColor,
                modifier =
                    Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        },
            )
        }
        Text(
            text = stringResource(id = tab.labelRes),
            color = contentColor,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
            modifier = Modifier.padding(Spacing.md),
        )
    }
}

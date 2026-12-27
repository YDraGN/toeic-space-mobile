package com.toeicspace.android.feature.onboarding.presentation.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.OnSeaHalo
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SceneImage
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.SpeechBubble
import com.toeicspace.android.core.ui.components.pageBackground
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.hardShadow
import com.toeicspace.android.feature.onboarding.presentation.model.OnboardingSlide
import com.toeicspace.android.feature.onboarding.presentation.model.OnboardingSlides

private val PhoneShape = RoundedCornerShape(26.dp)
private val PhoneFrame = 6.dp
private const val PHONE_RATIO = 390f / 844f

/** Below this the phone would be a stamp, so only the mascot stays. */
private val PhoneMinHeight = 200.dp
private val MascotMaxSize = 150.dp
private const val MASCOT_SHARE = 0.42f
private const val BUBBLE_SHARE = 0.4f
private const val SHEET_MAX_SHARE = 0.62f
private val SheetRadius = 26.dp
private val SheetTop = RoundedCornerShape(topStart = SheetRadius, topEnd = SheetRadius)

/**
 * One slide: the picture above a sheet with the words and [controls]. On a window wider than tall
 * the two stand side by side. [topPadding] keeps the phone clear of the bar over the picture.
 */
@Composable
internal fun OnboardingSlidePage(
    slide: OnboardingSlide,
    topPadding: Dp,
    modifier: Modifier = Modifier,
    controls: @Composable RowScope.() -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val sheetMax = maxHeight * SHEET_MAX_SHARE
        SceneImage(scene = slide.scene, modifier = Modifier.fillMaxSize())
        if (maxWidth > maxHeight) {
            Row {
                SlidePicture(slide, Modifier.weight(1f).fillMaxHeight().padding(top = topPadding))
                SlideSheet(
                    slide = slide,
                    shape = RectangleShape,
                    topPadding = topPadding,
                    controls = controls,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        } else {
            Column {
                SlidePicture(slide, Modifier.weight(1f).fillMaxWidth().padding(top = topPadding))
                SlideSheet(
                    slide = slide,
                    shape = SheetTop,
                    controls = controls,
                    modifier = Modifier.fillMaxWidth().heightIn(max = sheetMax),
                )
            }
        }
    }
}

@Composable
private fun SlidePicture(
    slide: OnboardingSlide,
    modifier: Modifier,
) {
    BoxWithConstraints(modifier = modifier.padding(horizontal = Spacing.md)) {
        val phoneHeight = maxHeight - Spacing.lg
        val bubbleWidth = maxWidth * BUBBLE_SHARE
        val mascotSize = minOf(maxWidth * MASCOT_SHARE, maxHeight / 2, MascotMaxSize)
        val hasPhone = phoneHeight >= PhoneMinHeight
        if (hasPhone) {
            PhoneScreen(
                screenRes = slide.screenRes,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .height(phoneHeight)
                        .aspectRatio(PHONE_RATIO, matchHeightConstraintsFirst = true),
            )
        }
        Column(
            modifier =
                Modifier
                    .align(if (hasPhone) Alignment.BottomStart else Alignment.BottomCenter)
                    .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            SpeechBubble(
                text = stringResource(slide.greetingRes),
                modifier = Modifier.widthIn(max = bubbleWidth),
            )
            MascotView(
                mascotResId = slide.mascotRes,
                size = mascotSize,
            )
        }
    }
}

@Composable
private fun PhoneScreen(
    @DrawableRes screenRes: Int,
    modifier: Modifier,
) {
    Image(
        painter = painterResource(screenRes),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = Alignment.TopCenter,
        modifier =
            modifier
                .hardShadow(PhoneShape)
                .clip(PhoneShape)
                .background(OnSeaHalo)
                .padding(PhoneFrame)
                .clip(RoundedCornerShape(20.dp)),
    )
}

@Composable
private fun SlideSheet(
    slide: OnboardingSlide,
    shape: Shape,
    modifier: Modifier,
    topPadding: Dp = Spacing.md,
    controls: @Composable RowScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .clip(shape)
                .pageBackground()
                .border(Dimens.strokeThin, CardBorder, shape)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Bottom + WindowInsetsSides.End,
                    ),
                ).padding(horizontal = Spacing.lg)
                .padding(top = topPadding, bottom = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd, Alignment.CenterVertically),
    ) {
        Text(
            text = stringResource(slide.titleRes),
            style = MaterialTheme.typography.headlineMedium,
            color = OceanicInk,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(slide.descriptionRes),
            style = MaterialTheme.typography.bodyLarge,
            color = InkSoft,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.xs),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            content = controls,
        )
    }
}

@ScreenPreviews
@Composable
private fun OnboardingSlidePagePreview() {
    PreviewTheme {
        OnboardingSlidePage(slide = OnboardingSlides[1], topPadding = 80.dp) {
            OnboardingPagerIndicator(pageCount = 3, currentPage = 1)
            PrimaryButton(text = "Tiếp theo", onClick = {})
        }
    }
}

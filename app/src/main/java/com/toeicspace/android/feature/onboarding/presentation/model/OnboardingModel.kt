package com.toeicspace.android.feature.onboarding.presentation.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.ToeicScene

/** One intro slide: a page of the app on a phone, standing in [scene] beside Oysteic. */
data class OnboardingSlide(
    val scene: ToeicScene,
    @get:DrawableRes val screenRes: Int,
    @get:DrawableRes val mascotRes: Int,
    @get:StringRes val greetingRes: Int,
    @get:StringRes val titleRes: Int,
    @get:StringRes val descriptionRes: Int,
)

internal val OnboardingSlides: List<OnboardingSlide> =
    listOf(
        OnboardingSlide(
            scene = ToeicScene.LIGHTHOUSE_MORNING,
            screenRes = R.drawable.img_onboarding_home,
            mascotRes = R.drawable.oy2_hello,
            greetingRes = R.string.onboarding_greeting_1,
            titleRes = R.string.onboarding_title_1,
            descriptionRes = R.string.onboarding_desc_1,
        ),
        OnboardingSlide(
            scene = ToeicScene.LIGHTHOUSE_DUSK,
            screenRes = R.drawable.img_onboarding_map,
            mascotRes = R.drawable.oy2_joy,
            greetingRes = R.string.onboarding_greeting_2,
            titleRes = R.string.onboarding_title_2,
            descriptionRes = R.string.onboarding_desc_2,
        ),
        OnboardingSlide(
            scene = ToeicScene.LIGHTHOUSE_NIGHT,
            screenRes = R.drawable.img_onboarding_classes,
            mascotRes = R.drawable.oy2_teamwork,
            greetingRes = R.string.onboarding_greeting_3,
            titleRes = R.string.onboarding_title_3,
            descriptionRes = R.string.onboarding_desc_3,
        ),
    )

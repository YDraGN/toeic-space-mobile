package com.toeicspace.android.core.ui.components

import androidx.annotation.DrawableRes
import com.toeicspace.android.R

/** The painted places behind page headers. Each part of the app has its own island. */
enum class ToeicScene(
    @get:DrawableRes val imageRes: Int,
) {
    LIGHTHOUSE_MORNING(R.drawable.img_scene_lighthouse_morning),
    LIGHTHOUSE_NOON(R.drawable.img_scene_lighthouse_noon),
    LIGHTHOUSE_DUSK(R.drawable.img_scene_lighthouse_dusk),
    LIGHTHOUSE_NIGHT(R.drawable.img_scene_lighthouse_night),
    WINDMILL(R.drawable.img_scene_windmill),
    WINDMILL_NIGHT(R.drawable.img_scene_windmill_night),
    WATCHTOWER(R.drawable.img_scene_watchtower),
    WATCHTOWER_NIGHT(R.drawable.img_scene_watchtower_night),
    VILLAGE(R.drawable.img_scene_village),
    IGLOO(R.drawable.img_scene_igloo),
}

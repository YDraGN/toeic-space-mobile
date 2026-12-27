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
    ;

    /** The same place after dark, for the full-screen games in the dark theme. */
    val atNight: ToeicScene
        get() =
            when (this) {
                WINDMILL -> WINDMILL_NIGHT
                WATCHTOWER -> WATCHTOWER_NIGHT
                LIGHTHOUSE_MORNING, LIGHTHOUSE_NOON, LIGHTHOUSE_DUSK -> LIGHTHOUSE_NIGHT
                else -> this
            }

    companion object {
        /** The lighthouse of the home page at that hour of the day. */
        fun lighthouseAt(hour: Int): ToeicScene =
            when (hour) {
                in 5..10 -> LIGHTHOUSE_MORNING
                in 11..15 -> LIGHTHOUSE_NOON
                in 16..17 -> LIGHTHOUSE_DUSK
                else -> LIGHTHOUSE_NIGHT
            }
    }
}

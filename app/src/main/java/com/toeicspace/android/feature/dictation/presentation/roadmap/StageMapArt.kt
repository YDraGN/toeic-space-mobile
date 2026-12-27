package com.toeicspace.android.feature.dictation.presentation.roadmap

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.toeicspace.android.R

/** The paintings of the five levels, cut in slices from top to bottom. */
private val MapSlices: List<List<Int>> =
    listOf(
        listOf(
            R.drawable.img_map_l1_00,
            R.drawable.img_map_l1_01,
            R.drawable.img_map_l1_02,
            R.drawable.img_map_l1_03,
            R.drawable.img_map_l1_04,
            R.drawable.img_map_l1_05,
            R.drawable.img_map_l1_06,
            R.drawable.img_map_l1_07,
            R.drawable.img_map_l1_08,
            R.drawable.img_map_l1_09,
            R.drawable.img_map_l1_10,
            R.drawable.img_map_l1_11,
            R.drawable.img_map_l1_12,
        ),
        listOf(
            R.drawable.img_map_l2_00,
            R.drawable.img_map_l2_01,
            R.drawable.img_map_l2_02,
            R.drawable.img_map_l2_03,
            R.drawable.img_map_l2_04,
            R.drawable.img_map_l2_05,
            R.drawable.img_map_l2_06,
            R.drawable.img_map_l2_07,
            R.drawable.img_map_l2_08,
            R.drawable.img_map_l2_09,
            R.drawable.img_map_l2_10,
        ),
        listOf(
            R.drawable.img_map_l3_00,
            R.drawable.img_map_l3_01,
            R.drawable.img_map_l3_02,
            R.drawable.img_map_l3_03,
            R.drawable.img_map_l3_04,
            R.drawable.img_map_l3_05,
            R.drawable.img_map_l3_06,
            R.drawable.img_map_l3_07,
            R.drawable.img_map_l3_08,
            R.drawable.img_map_l3_09,
            R.drawable.img_map_l3_10,
        ),
        listOf(
            R.drawable.img_map_l4_00,
            R.drawable.img_map_l4_01,
            R.drawable.img_map_l4_02,
            R.drawable.img_map_l4_03,
            R.drawable.img_map_l4_04,
            R.drawable.img_map_l4_05,
            R.drawable.img_map_l4_06,
            R.drawable.img_map_l4_07,
            R.drawable.img_map_l4_08,
            R.drawable.img_map_l4_09,
            R.drawable.img_map_l4_10,
        ),
        listOf(
            R.drawable.img_map_l5_00,
            R.drawable.img_map_l5_01,
            R.drawable.img_map_l5_02,
            R.drawable.img_map_l5_03,
            R.drawable.img_map_l5_04,
            R.drawable.img_map_l5_05,
            R.drawable.img_map_l5_06,
            R.drawable.img_map_l5_07,
            R.drawable.img_map_l5_08,
            R.drawable.img_map_l5_09,
            R.drawable.img_map_l5_10,
        ),
    )

/** Slices of the painting of [level], or none when it has no painting. */
@DrawableRes
internal fun mapSlices(level: Int): List<Int> = MapSlices.getOrElse(level - 1) { emptyList() }

private val PlaceNames =
    listOf(
        R.string.dictation_map_1,
        R.string.dictation_map_2,
        R.string.dictation_map_3,
        R.string.dictation_map_4,
        R.string.dictation_map_5,
    )

/** The place the level is painted as, "Đồng cỏ Khởi hành" for the first one. */
@StringRes
internal fun mapPlaceName(level: Int): Int = PlaceNames[(level - 1).mod(PlaceNames.size)]

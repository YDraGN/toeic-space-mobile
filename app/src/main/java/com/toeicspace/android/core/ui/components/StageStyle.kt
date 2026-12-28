package com.toeicspace.android.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.TagTone

/*
 * Shared by the vocabulary and grammar roadmaps, which both climb five stages towards TOEIC 990.
 */

/**
 * One tone per roadmap stage, climbing like the course level meter: calm mint for the first
 * stage, sky, lilac, peach, then blush for the last one. Lists of a stage take its tone, so a
 * stage reads as one color and the next stage as another.
 */
private val StageTones: List<TagTone>
    @Composable @ReadOnlyComposable
    get() = listOf(MintTone, SkyTone, LilacTone, PeachTone, BlushTone)

/** [order] is the stage's 1-based position in the roadmap. */
@Composable
@ReadOnlyComposable
fun stageTone(order: Int): TagTone = StageTones.let { it[Math.floorMod(order - 1, it.size)] }

/** Oysteic grows along the roadmap: says hello, reads, focuses, pushes on, then is proud. */
private val StageMascots =
    listOf(
        R.drawable.oy2_hello,
        R.drawable.oy2_reading,
        R.drawable.oy2_focus,
        R.drawable.oy2_determined,
        R.drawable.oy2_proud,
    )

/** The mascot on the card of the stage at [order] (1-based), cycling past the fifth. */
@DrawableRes
fun stageMascot(order: Int): Int = StageMascots[Math.floorMod(order - 1, StageMascots.size)]

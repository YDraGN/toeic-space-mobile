package com.toeicspace.android.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone

/*
 * Shared by the vocabulary and grammar roadmaps, which both climb five stages towards TOEIC 990.
 */

/**
 * One tone per roadmap stage, climbing like the course level meter: calm mint for the first
 * stage, sky, lilac, peach, then blush for the last one. Lists of a stage take its tone, so a
 * stage reads as one color and the next stage as another.
 */
private val StageTones = listOf(MintTone, SkyTone, LilacTone, PeachTone, BlushTone)

/** [order] is the stage's 1-based position in the roadmap. */
fun stageTone(order: Int): TagTone = StageTones[Math.floorMod(order - 1, StageTones.size)]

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

/** A small tinted label such as a part of speech or "Bài 03". */
@Composable
fun ToneLabel(
    text: String,
    tone: TagTone,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = tone.content,
        maxLines = 1,
        modifier =
            modifier
                .background(tone.container, MaterialTheme.shapes.extraSmall)
                .padding(horizontal = Spacing.sm, vertical = Spacing.space2),
    )
}

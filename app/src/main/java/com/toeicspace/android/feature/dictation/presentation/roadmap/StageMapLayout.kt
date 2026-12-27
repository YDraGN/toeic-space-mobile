package com.toeicspace.android.feature.dictation.presentation.roadmap

import kotlin.math.sin

/** A point of the map, in the units of its painting: [StageMapLayout.WIDTH] across. */
data class MapPoint(
    val x: Float,
    val y: Float,
)

/**
 * Where the stages of a level stand on the winding road. The paintings of the five levels were made
 * with these same numbers, so the nodes land on the painted road. For any other number of stages
 * the road is drawn by the app on plain paper instead ([hasPainting] is false).
 */
class StageMapLayout(
    level: Int,
    stageCount: Int,
) {
    val stages: List<MapPoint>
    val height: Float
    val hasPainting: Boolean = PaintedStageCounts[level] == stageCount

    init {
        val section = if (stageCount <= SHORT_LEVEL) SHORT_SECTION else LONG_SECTION
        var y = FIRST_STAGE_Y
        var event = 0
        stages =
            List(stageCount) { index ->
                if (index > 0 && index % section == 0) {
                    // Every other break in the road is a river, which needs room for its bridge.
                    y += if (event % 2 == 0) RIVER_GAP else LANDMARK_GAP
                    event++
                }
                val bend = AMPLITUDE * sin(index * BEND_STEP + level)
                val sway = AMPLITUDE * SWAY_SHARE * sin(index * SWAY_STEP + 1)
                MapPoint(x = WIDTH / 2 + (bend + sway).toFloat(), y = y).also { y += STAGE_STEP }
            }
        val foot = if (level == CASTLE_LEVEL) CASTLE_FOOT else MAP_FOOT
        height = y + END_GAP + foot
    }

    /** The stages whose node touches the band from [top] to [bottom]. */
    fun stagesIn(
        top: Float,
        bottom: Float,
    ): IntRange {
        val first = stages.indexOfFirst { it.y >= top - NODE_REACH }
        val last = stages.indexOfLast { it.y <= bottom + NODE_REACH }
        return if (first < 0 || last < first) IntRange.EMPTY else first..last
    }

    companion object {
        const val WIDTH = 390f

        /** Height of one slice of a painting; the last one is shorter. */
        const val SLICE_HEIGHT = 1024f
        const val SIGN_TOP = 212f
        const val TITLE_TOP = 166f

        /** The number of stages each painting was made for. */
        private val PaintedStageCounts = mapOf(1 to 100, 2 to 80, 3 to 80, 4 to 80, 5 to 80)

        private const val FIRST_STAGE_Y = 410f
        private const val STAGE_STEP = 112f
        private const val SHORT_LEVEL = 20
        private const val SHORT_SECTION = 5
        private const val LONG_SECTION = 6
        private const val RIVER_GAP = 84f
        private const val LANDMARK_GAP = 36f
        private const val AMPLITUDE = 97.5
        private const val BEND_STEP = 0.62
        private const val SWAY_SHARE = 0.16
        private const val SWAY_STEP = 1.9
        private const val END_GAP = 30f
        private const val MAP_FOOT = 190f
        private const val CASTLE_LEVEL = 5
        private const val CASTLE_FOOT = 250f
        private const val NODE_REACH = 70f
    }
}

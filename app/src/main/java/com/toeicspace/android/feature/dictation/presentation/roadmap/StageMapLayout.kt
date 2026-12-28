package com.toeicspace.android.feature.dictation.presentation.roadmap

import kotlin.math.sin

/** A point of the map, in the units of its painting: [StageMapLayout.WIDTH] across. */
data class MapPoint(
    val x: Float,
    val y: Float,
)

/**
 * Where the stages of a level stand on the winding road. The paintings of the five levels were made
 * with these same numbers, so the nodes land on the painted road. Courses come and go on the
 * server: another number of stages stands closer together or further apart on the same painted
 * road, and a short level uses only the top of it. Only a level with far more stages than its
 * painting has room for gets a road drawn by the app instead ([hasPainting] is false).
 */
class StageMapLayout(
    level: Int,
    stageCount: Int,
) {
    val stages: List<MapPoint>
    val height: Float

    /** Height of the whole painting, of which [height] may show only the top. */
    val paintingHeight: Float
    val hasPainting: Boolean

    init {
        val painted = PaintedStageCounts[level]
        val foot = if (level == CASTLE_LEVEL) CASTLE_FOOT else MAP_FOOT
        hasPainting = painted != null && stageCount <= painted * MOST_CROWDED
        val road = roadPoints(level, if (hasPainting && painted != null) painted else stageCount)
        val roadHeight = (road.lastOrNull()?.y ?: FIRST_STAGE_Y) + STAGE_STEP + END_GAP + foot
        paintingHeight = roadHeight
        if (stageCount * 2 < road.size) {
            stages = road.take(stageCount)
            val end = (stages.lastOrNull()?.y ?: FIRST_STAGE_Y) + STAGE_STEP + END_GAP + foot
            height = minOf(end, roadHeight)
        } else {
            stages = spreadAlong(road, stageCount)
            height = roadHeight
        }
    }

    /** The stages a painting was made for: one step apart, with room for rivers and landmarks. */
    private fun roadPoints(
        level: Int,
        count: Int,
    ): List<MapPoint> {
        val section = if (count <= SHORT_LEVEL) SHORT_SECTION else LONG_SECTION
        var y = FIRST_STAGE_Y
        var event = 0
        return List(count) { index ->
            if (index > 0 && index % section == 0) {
                // Every other break in the road is a river, which needs room for its bridge.
                y += if (event % 2 == 0) RIVER_GAP else LANDMARK_GAP
                event++
            }
            val bend = AMPLITUDE * sin(index * BEND_STEP + level)
            val sway = AMPLITUDE * SWAY_SHARE * sin(index * SWAY_STEP + 1)
            MapPoint(x = WIDTH / 2 + (bend + sway).toFloat(), y = y).also { y += STAGE_STEP }
        }
    }

    /** [count] points evenly along the curve through [road], from its first point to its last. */
    private fun spreadAlong(
        road: List<MapPoint>,
        count: Int,
    ): List<MapPoint> {
        if (count == road.size || count < 2 || road.size < 2) return road.take(count)
        val before = MapPoint(WIDTH / 2, ROAD_START_Y)
        val after = MapPoint(WIDTH / 2, road.last().y + STAGE_STEP + END_GAP)
        return List(count) { index ->
            val at = index * (road.size - 1f) / (count - 1)
            val from = at.toInt().coerceAtMost(road.size - 2)
            val t = at - from
            val p0 = road.getOrElse(from - 1) { before }
            val p1 = road[from]
            val p2 = road[from + 1]
            val p3 = road.getOrElse(from + 2) { after }
            MapPoint(
                x = catmullRom(p0.x, p1.x, p2.x, p3.x, t),
                y = catmullRom(p0.y, p1.y, p2.y, p3.y, t),
            )
        }
    }

    /** The curve the painted road follows between its second and third point. */
    private fun catmullRom(
        a: Float,
        b: Float,
        c: Float,
        d: Float,
        t: Float,
    ): Float {
        val linear = (c - a) * t
        val square = (2 * a - 5 * b + 4 * c - d) * t * t
        val cube = (3 * b - a - 3 * c + d) * t * t * t
        return (2 * b + linear + square + cube) / 2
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

        /** More stages than this share of the painted ones would overlap on the road. */
        private const val MOST_CROWDED = 1.3f

        /** The last bend of the painted road before the first stage. */
        private const val ROAD_START_Y = 334f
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

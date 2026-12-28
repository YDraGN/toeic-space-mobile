package com.toeicspace.android.feature.dictation.presentation.roadmap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StageMapLayoutTest {
    private class Painted(
        val level: Int,
        val count: Int,
        val height: Float,
        val points: List<Triple<Int, Float, Float>>,
    )

    /** Numbers printed by the script that painted the maps: the nodes must land on its road. */
    private val paintings =
        listOf(
            Painted(
                level = 1,
                count = 100,
                height = 12790f,
                points =
                    listOf(
                        Triple(0, 290f, 410f),
                        Triple(6, 95f, 1166f),
                        Triple(99, 161f, 12458f),
                    ),
            ),
            Painted(
                level = 2,
                count = 80,
                height = 10394f,
                points =
                    listOf(
                        Triple(0, 297f, 410f),
                        Triple(6, 140f, 1166f),
                        Triple(79, 264f, 10062f),
                    ),
            ),
            Painted(
                level = 3,
                count = 80,
                height = 10394f,
                points =
                    listOf(
                        Triple(0, 222f, 410f),
                        Triple(6, 234f, 1166f),
                        Triple(79, 296f, 10062f),
                    ),
            ),
            Painted(
                level = 4,
                count = 80,
                height = 10394f,
                points =
                    listOf(
                        Triple(0, 134f, 410f),
                        Triple(6, 289f, 1166f),
                        Triple(79, 240f, 10062f),
                    ),
            ),
            Painted(
                level = 5,
                count = 80,
                height = 10454f,
                points =
                    listOf(
                        Triple(0, 115f, 410f),
                        Triple(6, 256f, 1166f),
                        Triple(79, 147f, 10062f),
                    ),
            ),
        )

    @Test
    fun stagesStandOnThePaintedRoad() {
        paintings.forEach { painted ->
            val layout = StageMapLayout(painted.level, painted.count)
            assertTrue(layout.hasPainting)
            assertEquals(painted.height, layout.height, 1f)
            painted.points.forEach { (index, x, y) ->
                assertEquals("x of ${painted.level}/$index", x, layout.stages[index].x, 1f)
                assertEquals("y of ${painted.level}/$index", y, layout.stages[index].y, 1f)
            }
        }
    }

    @Test
    fun slicesCoverThePaintingAndNoMore() {
        paintings.forEach { painted ->
            val covered = mapSlices(painted.level).size * StageMapLayout.SLICE_HEIGHT
            assertTrue(covered >= painted.height)
            assertTrue(covered - StageMapLayout.SLICE_HEIGHT < painted.height)
        }
    }

    @Test
    fun moreStagesStandCloserTogetherOnTheSamePainting() {
        val painted = StageMapLayout(level = 2, stageCount = 80)
        val layout = StageMapLayout(level = 2, stageCount = 90)
        assertTrue(layout.hasPainting)
        assertEquals(90, layout.stages.size)
        assertEquals(painted.height, layout.height, 0f)
        assertEquals(painted.stages.first().y, layout.stages.first().y, 0.1f)
        assertEquals(painted.stages.last().x, layout.stages.last().x, 0.1f)
        assertEquals(painted.stages.last().y, layout.stages.last().y, 0.1f)
        val steps = layout.stages.zipWithNext { a, b -> b.y - a.y }
        assertTrue("nodes would overlap: ${steps.min()}", steps.min() > 85f)
    }

    @Test
    fun aShortLevelUsesTheTopOfThePainting() {
        val painted = StageMapLayout(level = 3, stageCount = 80)
        val layout = StageMapLayout(level = 3, stageCount = 12)
        assertTrue(layout.hasPainting)
        assertEquals(painted.stages.take(12), layout.stages)
        assertTrue(layout.height < painted.height)
        assertEquals(painted.height, layout.paintingHeight, 0f)
    }

    @Test
    fun everyLevelKeepsItsPaintingWhenItsCoursesChange() {
        (1..5).forEach { level ->
            listOf(1, 40, 79, 80, 90, 100).forEach { count ->
                assertTrue("$level/$count", StageMapLayout(level, count).hasPainting)
            }
        }
    }

    @Test
    fun farTooManyStagesHaveNoPainting() {
        assertFalse(StageMapLayout(level = 2, stageCount = 200).hasPainting)
        assertFalse(StageMapLayout(level = 9, stageCount = 80).hasPainting)
    }

    @Test
    fun onlyStagesNearTheScreenAreShown() {
        val layout = StageMapLayout(level = 1, stageCount = 100)
        val shown = layout.stagesIn(top = 0f, bottom = 700f)
        assertEquals(0, shown.first)
        assertTrue(shown.last in 2..4)
        assertEquals(99, layout.stagesIn(top = layout.height - 300f, bottom = layout.height).last)
        assertTrue(layout.stagesIn(top = 20_000f, bottom = 21_000f).isEmpty())
    }

    @Test
    fun aLevelWithoutStagesDoesNotCrash() {
        val layout = StageMapLayout(level = 1, stageCount = 0)
        assertTrue(layout.stages.isEmpty())
        assertTrue(layout.stagesIn(0f, 1000f).isEmpty())
    }
}

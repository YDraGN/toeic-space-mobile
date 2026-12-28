package com.toeicspace.android.feature.profile.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class AvatarCropTest {
    private val shapes =
        listOf(
            1000 to 1000,
            3000 to 4000,
            4000 to 3000,
            1080 to 2400,
            12000 to 2000,
            500 to 9000,
            1 to 1,
        )

    @Test
    fun `the photo covers the whole window for every shape, angle, zoom and position`() {
        for ((width, height) in shapes) {
            for (rotation in -180..180 step 15) {
                for (zoom in listOf(1f, 1.35f, 2f, 3f)) {
                    for (direction in 0 until 360 step 30) {
                        val far = Math.toRadians(direction.toDouble())
                        val crop =
                            AvatarCrop(
                                rotation = rotation.toFloat(),
                                zoom = zoom,
                                offset =
                                    CropOffset(
                                        (50 * cos(far)).toFloat(),
                                        (50 * sin(far)).toFloat(),
                                    ),
                            ).coveringWindow(width, height)
                        assertCovers(crop, width, height)
                    }
                }
            }
        }
    }

    @Test
    fun `a photo dragged too far stops with its edge on the window`() {
        val crop =
            AvatarCrop(offset = CropOffset(x = 9f, y = -9f)).coveringWindow(3000, 4000)

        assertEquals(0.5f - 0.47f, crop.offset.x, TOLERANCE)
        assertEquals(-(4f / 3 / 2 - 0.47f), crop.offset.y, TOLERANCE)
    }

    @Test
    fun `a crop that already covers the window is left alone`() {
        val crop = AvatarCrop(rotation = 30f, zoom = 2f, offset = CropOffset(0.2f, -0.1f))

        val fitted = crop.coveringWindow(3000, 4000)

        assertEquals(crop.rotation, fitted.rotation, TOLERANCE)
        assertEquals(crop.zoom, fitted.zoom, TOLERANCE)
        assertEquals(crop.offset.x, fitted.offset.x, TOLERANCE)
        assertEquals(crop.offset.y, fitted.offset.y, TOLERANCE)
    }

    @Test
    fun `zooming out pulls an edge back over the window`() {
        val crop =
            AvatarCrop(zoom = 3f, offset = CropOffset(x = 1f))
                .coveringWindow(1000, 1000)
                .zoomedTo(1f)
                .coveringWindow(1000, 1000)

        assertEquals(1f, crop.zoom, TOLERANCE)
        assertCovers(crop, 1000, 1000)
    }

    @Test
    fun `zoom stays between one and three times`() {
        assertEquals(3f, AvatarCrop(zoom = 2f).transformed(scale = 10f).zoom, TOLERANCE)
        assertEquals(1f, AvatarCrop(zoom = 2f).transformed(scale = 0.01f).zoom, TOLERANCE)
    }

    @Test
    fun `turning past half a circle wraps to the other end of the slider`() {
        assertEquals(-170f, AvatarCrop(rotation = 170f).transformed(turn = 20f).rotation, TOLERANCE)
        assertEquals(
            170f,
            AvatarCrop(rotation = -170f).transformed(turn = -20f).rotation,
            TOLERANCE,
        )
        assertEquals(180f, AvatarCrop().rotatedTo(180f).rotation, TOLERANCE)
        assertEquals(-180f, AvatarCrop().rotatedTo(-180f).rotation, TOLERANCE)
    }

    @Test
    fun `a pinch keeps the point between the fingers in place`() {
        val start = AvatarCrop(rotation = 20f, zoom = 1.5f, offset = CropOffset(0.1f, 0.05f))
        val pivot = CropOffset(0.2f, -0.15f)
        val before = start.photoPointAt(pivot)

        val pinched = start.transformed(scale = 1.4f, turn = 35f, pivot = pivot)

        val after = pinched.photoPointAt(pivot)
        assertEquals(55f, pinched.rotation, TOLERANCE)
        assertEquals(2.1f, pinched.zoom, TOLERANCE)
        assertEquals(before.x, after.x, TOLERANCE)
        assertEquals(before.y, after.y, TOLERANCE)
    }

    @Test
    fun `the sliders keep what is in the middle of the window`() {
        val start = AvatarCrop(zoom = 1.5f, offset = CropOffset(0.2f, 0.1f))
        val middle = start.photoPointAt(CropOffset())

        val changed = start.rotatedTo(75f).zoomedTo(2.5f).photoPointAt(CropOffset())

        assertEquals(middle.x, changed.x, TOLERANCE)
        assertEquals(middle.y, changed.y, TOLERANCE)
    }

    @Test
    fun `preview and upload place the photo alike whatever their pixel sizes`() {
        val crop =
            AvatarCrop(rotation = 40f, zoom = 1.8f, offset = CropOffset(0.12f, -0.2f))
                .coveringWindow(1500, 2000)

        // The editor's decoded photo is larger than the encoder's, and so is its window.
        val preview = crop.placement(1500, 2000, windowDiameter = 900f)
        val upload = crop.placement(750, 1000, windowDiameter = 512f)

        assertEquals(preview.centerX / 900f, upload.centerX / 512f, TOLERANCE)
        assertEquals(preview.centerY / 900f, upload.centerY / 512f, TOLERANCE)
        assertEquals(preview.rotation, upload.rotation, TOLERANCE)
        assertEquals(1500 * preview.scale / 900f, 750 * upload.scale / 512f, TOLERANCE)
    }

    @Test
    fun `the default crop is centered on the short side`() {
        val placement = AvatarCrop().placement(4000, 3000, windowDiameter = 470f)

        assertEquals(0f, placement.centerX, TOLERANCE)
        assertEquals(0f, placement.centerY, TOLERANCE)
        // The short side fills the 500 px frame around the window.
        assertEquals(500f, 3000 * placement.scale, 0.01f)
    }

    @Test
    fun `large photos are decoded shrunk but stay sharp at full zoom`() {
        for ((width, height) in listOf(4000 to 3000, 8160 to 6144, 6144 to 8160, 9000 to 9000)) {
            for (zoom in listOf(1f, 2f, 3f)) {
                val sample = avatarSampleSize(width, height, zoom, windowPixels = 512)
                val shortSide = minOf(width, height) / sample

                assertTrue(shortSide * 0.94f / zoom >= 512 * 0.74f)
                assertTrue(1L * width / sample * (height / sample) <= MAX_DECODED_PIXELS)
            }
        }
        assertEquals(2, avatarSampleSize(4000, 3000, zoom = 3f, windowPixels = 512))
        assertEquals(1, avatarSampleSize(400, 300, zoom = 1f, windowPixels = 512))
    }

    @Test
    fun `a huge panorama is capped by its pixel count`() {
        val sample = avatarSampleSize(40_000, 2_000, zoom = 3f, windowPixels = 512)

        assertTrue(40_000L / sample * (2_000 / sample) <= MAX_DECODED_PIXELS)
    }

    @Test
    fun `small photos are not blown up`() {
        assertEquals(94, AvatarCrop().sourcePixels(shortSide = 100))
        assertEquals(1, AvatarCrop(zoom = 3f).sourcePixels(shortSide = 1))
    }

    /** Checks the rim of the window, point by point, against the photo's rectangle. */
    private fun assertCovers(
        crop: AvatarCrop,
        width: Int,
        height: Int,
    ) {
        val placement = crop.placement(width, height, windowDiameter = 1f)
        val angle = Math.toRadians(-placement.rotation.toDouble())
        val halfWidth = width * placement.scale / 2.0
        val halfHeight = height * placement.scale / 2.0
        for (degrees in 0 until 360 step 5) {
            val rim = Math.toRadians(degrees.toDouble())
            val x = cos(rim) / 2 - placement.centerX
            val y = sin(rim) / 2 - placement.centerY
            val photoX = x * cos(angle) - y * sin(angle)
            val photoY = x * sin(angle) + y * cos(angle)
            assertTrue(
                "$width x $height $crop leaves a gap at $degrees",
                photoX in -halfWidth - GAP..halfWidth + GAP &&
                    photoY in -halfHeight - GAP..halfHeight + GAP,
            )
        }
        assertTrue(hypot(crop.offset.x, crop.offset.y).isFinite())
    }

    /** The point of the photo, from its middle and at zoom 1, shown at [point] of the frame. */
    private fun AvatarCrop.photoPointAt(point: CropOffset): CropOffset {
        val angle = Math.toRadians(-rotation.toDouble())
        val x = (point.x - offset.x) / zoom
        val y = (point.y - offset.y) / zoom
        return CropOffset(
            x = (x * cos(angle) - y * sin(angle)).toFloat(),
            y = (x * sin(angle) + y * cos(angle)).toFloat(),
        )
    }

    private companion object {
        const val TOLERANCE = 0.0005f
        const val GAP = 0.0005
    }
}

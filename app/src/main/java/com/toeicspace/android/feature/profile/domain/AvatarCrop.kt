package com.toeicspace.android.feature.profile.domain

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** A move, in fractions of the crop frame's width; x grows to the right and y downwards. */
data class CropOffset(
    val x: Float = 0f,
    val y: Float = 0f,
)

/**
 * Where a photo lies under the round window of the avatar editor. The window sits in the middle of a
 * square frame and takes [CIRCLE_FRACTION] of its width; at [MIN_ZOOM] the photo's short side fills
 * the frame. Everything is relative to the frame, so one crop gives the same picture on a phone, on
 * a tablet and in the uploaded file.
 */
data class AvatarCrop(
    /** Clockwise degrees, from -[MAX_ROTATION] to [MAX_ROTATION]. */
    val rotation: Float = 0f,
    /** From [MIN_ZOOM] to [MAX_ZOOM]. */
    val zoom: Float = MIN_ZOOM,
    /** From the middle of the window to the middle of the photo. */
    val offset: CropOffset = CropOffset(),
) {
    /**
     * The nearest crop where a photo of this size covers the whole window, whatever its shape and
     * angle. The limit is worked out along the photo's own sides: the window stays inside the photo
     * as long as its middle is at least one radius away from each of the four.
     */
    fun coveringWindow(
        photoWidth: Int,
        photoHeight: Int,
    ): AvatarCrop {
        val zoom = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        val rotation = normalizeRotation(rotation)
        val shortSide = min(photoWidth, photoHeight).toFloat()
        val radius = CIRCLE_FRACTION / 2
        val slackX = max(0f, zoom * photoWidth / shortSide / 2 - radius)
        val slackY = max(0f, zoom * photoHeight / shortSide / 2 - radius)
        val alongSides = offset.rotated(-rotation)
        return AvatarCrop(
            rotation = rotation,
            zoom = zoom,
            offset =
                CropOffset(
                    x = alongSides.x.coerceIn(-slackX, slackX),
                    y = alongSides.y.coerceIn(-slackY, slackY),
                ).rotated(rotation),
        )
    }

    /**
     * Moves by [pan], then turns by [turn] degrees and scales by [scale] around [pivot], a point
     * measured from the middle of the window. What lies under the pivot stays there.
     */
    fun transformed(
        pan: CropOffset = CropOffset(),
        scale: Float = 1f,
        turn: Float = 0f,
        pivot: CropOffset = CropOffset(),
    ): AvatarCrop {
        val newZoom = (zoom * scale).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val fromPivot =
            CropOffset(offset.x - pivot.x, offset.y - pivot.y).rotated(turn)
        val applied = newZoom / zoom
        return AvatarCrop(
            rotation = normalizeRotation(rotation + turn),
            zoom = newZoom,
            offset =
                CropOffset(
                    x = pivot.x + pan.x + fromPivot.x * applied,
                    y = pivot.y + pan.y + fromPivot.y * applied,
                ),
        )
    }

    /** Turns to [degrees] around the middle of the window, so what the learner framed stays in it. */
    fun rotatedTo(degrees: Float): AvatarCrop =
        transformed(turn = degrees - rotation).copy(rotation = normalizeRotation(degrees))

    /** Scales to [target] around the middle of the window. */
    fun zoomedTo(target: Float): AvatarCrop = transformed(scale = target / zoom)

    /**
     * Where to draw a photo so that this crop fills a window of [windowDiameter] pixels. The editor
     * and the encoder both draw from this, which is what makes the upload match the preview.
     */
    fun placement(
        photoWidth: Int,
        photoHeight: Int,
        windowDiameter: Float,
    ): PhotoPlacement {
        val frame = windowDiameter / CIRCLE_FRACTION
        return PhotoPlacement(
            centerX = offset.x * frame,
            centerY = offset.y * frame,
            rotation = rotation,
            scale = frame * zoom / min(photoWidth, photoHeight),
        )
    }

    companion object {
        /** The window's diameter as a part of the frame's width. */
        const val CIRCLE_FRACTION = 0.94f
        const val MIN_ZOOM = 1f
        const val MAX_ZOOM = 3f
        const val MAX_ROTATION = 180f
    }
}

/**
 * Draw the photo with its middle at ([centerX], [centerY]) from the middle of the window, scaled by
 * [scale] and then turned clockwise by [rotation] degrees around its own middle.
 */
data class PhotoPlacement(
    val centerX: Float,
    val centerY: Float,
    val rotation: Float,
    val scale: Float,
)

/** Photo pixels across the window: more output pixels than this would only blow the photo up. */
internal fun AvatarCrop.sourcePixels(shortSide: Int): Int =
    max(1, (shortSide * AvatarCrop.CIRCLE_FRACTION / zoom).toInt())

/**
 * How many times smaller to decode a photo so that a window of [windowPixels] at [zoom] still gets
 * about one photo pixel per output pixel. Never keeps more than [MAX_DECODED_PIXELS].
 */
internal fun avatarSampleSize(
    photoWidth: Int,
    photoHeight: Int,
    zoom: Float,
    windowPixels: Int,
): Int {
    val needed = windowPixels * zoom / AvatarCrop.CIRCLE_FRACTION
    // Going a little under is invisible after compression and often halves the decoded size.
    val forSharpness = (min(photoWidth, photoHeight) / (needed * ACCEPTED_SHARPNESS)).toInt()
    var sample = max(1, forSharpness)
    while (photoWidth.toLong() / sample * (photoHeight / sample) > MAX_DECODED_PIXELS) sample++
    return sample
}

private const val ACCEPTED_SHARPNESS = 0.75f

/** 48 MB at four bytes per pixel; only very long panoramas ever reach it. */
internal const val MAX_DECODED_PIXELS = 12_000_000L

private const val FULL_TURN = 360f

/** Brings any angle into -180..180, keeping both ends so the slider can rest on either. */
private fun normalizeRotation(degrees: Float): Float {
    if (abs(degrees) <= AvatarCrop.MAX_ROTATION) return degrees
    val turned = (degrees + AvatarCrop.MAX_ROTATION).mod(FULL_TURN)
    return turned - AvatarCrop.MAX_ROTATION
}

private fun CropOffset.rotated(degrees: Float): CropOffset {
    val angle = Math.toRadians(degrees.toDouble())
    val cos = cos(angle)
    val sin = sin(angle)
    return CropOffset(
        x = (x * cos - y * sin).toFloat(),
        y = (x * sin + y * cos).toFloat(),
    )
}

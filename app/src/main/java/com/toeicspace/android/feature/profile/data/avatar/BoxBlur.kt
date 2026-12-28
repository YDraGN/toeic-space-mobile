package com.toeicspace.android.feature.profile.data.avatar

private const val PASSES = 3
private const val CHANNEL_MASK = 0xFF
private val ChannelShifts = intArrayOf(24, 16, 8, 0)

/** Blurs ARGB [pixels] in place. Three box passes are close to a Gaussian blur. */
internal fun boxBlur(
    pixels: IntArray,
    width: Int,
    height: Int,
    radius: Int,
) {
    val buffer = IntArray(pixels.size)
    repeat(PASSES) {
        blurLines(
            pixels,
            buffer,
            lines = height,
            length = width,
            lineStep = width,
            step = 1,
            radius,
        )
        blurLines(
            buffer,
            pixels,
            lines = width,
            length = height,
            lineStep = 1,
            step = width,
            radius,
        )
    }
}

/** Averages each pixel with [radius] neighbors on both sides; the end pixels repeat outwards. */
private fun blurLines(
    source: IntArray,
    target: IntArray,
    lines: Int,
    length: Int,
    lineStep: Int,
    step: Int,
    radius: Int,
) {
    val count = radius * 2 + 1
    for (line in 0 until lines) {
        val start = line * lineStep
        for (index in 0 until length) {
            var blurred = 0
            for (shift in ChannelShifts) {
                var sum = 0
                for (offset in -radius..radius) {
                    val neighbor = (index + offset).coerceIn(0, length - 1)
                    sum += (source[start + neighbor * step] ushr shift) and CHANNEL_MASK
                }
                blurred = blurred or ((sum / count) shl shift)
            }
            target[start + index * step] = blurred
        }
    }
}

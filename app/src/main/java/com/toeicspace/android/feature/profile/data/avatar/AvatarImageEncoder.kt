package com.toeicspace.android.feature.profile.data.avatar

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import com.toeicspace.android.core.common.Dispatcher
import com.toeicspace.android.core.common.ToeicDispatchers
import com.toeicspace.android.feature.profile.domain.AvatarCrop
import com.toeicspace.android.feature.profile.domain.PhotoPlacement
import com.toeicspace.android.feature.profile.domain.sourcePixels
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import kotlin.math.min

/** Content type of the encoded avatar; the upload URL is signed for exactly this type. */
const val AVATAR_CONTENT_TYPE = "image/webp"

/** Turns a picked image into the bytes uploaded as the avatar. */
fun interface AvatarImageEncoder {
    /** The encoded [crop] of the image, or null when the file cannot be read as an image. */
    suspend fun encode(
        imageUri: String,
        crop: AvatarCrop,
    ): ByteArray?
}

/**
 * Cuts the square around the editor's round window out of the picked photo, at most
 * [AVATAR_SIZE_PX] a side, and compresses it to WebP, like the web client, so a phone photo of
 * several MB becomes a few dozen KB before upload.
 */
class AndroidAvatarImageEncoder
    @Inject
    constructor(
        private val decoder: AvatarPhotoDecoder,
        @param:Dispatcher(ToeicDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
    ) : AvatarImageEncoder {
        override suspend fun encode(
            imageUri: String,
            crop: AvatarCrop,
        ): ByteArray? =
            withContext(ioDispatcher) {
                decoder.decode(imageUri, crop.zoom)?.let { photo ->
                    val fitted = crop.coveringWindow(photo.bitmap.width, photo.bitmap.height)
                    val side = min(AVATAR_SIZE_PX, fitted.sourcePixels(photo.fileShortSide))
                    photo.bitmap.cutOut(fitted, side).toWebp()
                }
            }

        private fun Bitmap.cutOut(
            crop: AvatarCrop,
            side: Int,
        ): Bitmap {
            val output = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
            val placement = crop.placement(width, height, windowDiameter = side.toFloat())
            // The photo covers the round window, but a turned one can miss a corner of the square
            // around it. Its edge pixels run on there, so no place sees an empty corner.
            val shader = BitmapShader(this, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            shader.setLocalMatrix(placement.toMatrix(width, height, side))
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
            paint.shader = shader
            Canvas(output).drawPaint(paint)
            return output
        }

        private fun PhotoPlacement.toMatrix(
            photoWidth: Int,
            photoHeight: Int,
            side: Int,
        ) = Matrix().apply {
            setTranslate(-photoWidth / 2f, -photoHeight / 2f)
            postScale(scale, scale)
            postRotate(rotation)
            postTranslate(side / 2f + centerX, side / 2f + centerY)
        }

        private fun Bitmap.toWebp(): ByteArray {
            val format =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
            return ByteArrayOutputStream().use { stream ->
                compress(format, WEBP_QUALITY, stream)
                stream.toByteArray()
            }
        }

        private companion object {
            const val WEBP_QUALITY = 85
        }
    }

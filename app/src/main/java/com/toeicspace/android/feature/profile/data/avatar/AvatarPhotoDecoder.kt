package com.toeicspace.android.feature.profile.data.avatar

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import com.toeicspace.android.feature.profile.domain.avatarSampleSize
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import kotlin.math.min

/** The uploaded avatar is a square of at most this many pixels a side. */
internal const val AVATAR_SIZE_PX = 512

internal class DecodedPhoto(
    val bitmap: Bitmap,
    /** Short side of the file itself, before it was shrunk. */
    val fileShortSide: Int,
)

/**
 * The one way picked photos are read, for the editor and for the upload alike: upright (the decoder
 * applies the EXIF orientation) and shrunk while decoding, so a 50 MP photo never sits in memory.
 */
class AvatarPhotoDecoder
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        /** Blocking. Keeps enough pixels for an avatar cut out at [zoom]; null when unreadable. */
        internal fun decode(
            imageUri: String,
            zoom: Float,
        ): DecodedPhoto? =
            try {
                val source =
                    ImageDecoder.createSource(context.contentResolver, Uri.parse(imageUri))
                var fileShortSide = 1
                val bitmap =
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        val size = info.size
                        fileShortSide = min(size.width, size.height)
                        decoder.setTargetSampleSize(
                            avatarSampleSize(size.width, size.height, zoom, AVATAR_SIZE_PX),
                        )
                        // Hardware bitmaps cannot be blurred or drawn on a software canvas.
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                DecodedPhoto(bitmap, fileShortSide)
            } catch (_: IOException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            } catch (_: SecurityException) {
                // The grant on the picked photo is gone, for example after a restart.
                null
            } catch (_: OutOfMemoryError) {
                null
            }
    }

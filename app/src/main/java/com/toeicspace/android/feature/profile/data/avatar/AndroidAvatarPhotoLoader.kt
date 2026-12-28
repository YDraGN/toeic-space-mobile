package com.toeicspace.android.feature.profile.data.avatar

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.toeicspace.android.core.common.Dispatcher
import com.toeicspace.android.core.common.ToeicDispatchers
import com.toeicspace.android.feature.profile.domain.AvatarCrop
import com.toeicspace.android.feature.profile.domain.AvatarPhoto
import com.toeicspace.android.feature.profile.domain.AvatarPhotoLoader
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

/** Short side of the blurred copy: tiny, since stretching it back hides what is left of it. */
private const val BLURRED_SHORT_SIDE = 96

/** Together with three passes this matches the design's 7 px blur on a 282 px frame. */
private const val BLUR_RADIUS = 2

/**
 * Loads the photo for the editor. The blurred copy is made here instead of with `Modifier.blur`,
 * which does nothing before Android 12, so the editor looks the same on every version.
 */
class AndroidAvatarPhotoLoader
    @Inject
    constructor(
        private val decoder: AvatarPhotoDecoder,
        @param:Dispatcher(ToeicDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
    ) : AvatarPhotoLoader {
        override suspend fun load(imageUri: String): AvatarPhoto? =
            withContext(ioDispatcher) {
                val bitmap =
                    decoder.decode(imageUri, AvatarCrop.MAX_ZOOM)?.bitmap
                        ?: return@withContext null
                // Shown at a third of its size at first; without mipmaps that would shimmer.
                bitmap.setHasMipMap(true)
                AvatarPhoto(
                    image = bitmap.asImageBitmap(),
                    blurred = bitmap.blurredCopy().asImageBitmap(),
                )
            }

        private fun Bitmap.blurredCopy(): Bitmap {
            var small = this
            // Halving step by step averages every pixel; one big jump would skip most of them.
            while (min(small.width, small.height) >= BLURRED_SHORT_SIDE * 2) {
                small = small.scaledTo(small.width / 2, small.height / 2)
            }
            // The last step lands on one size, so every photo gets the same amount of blur.
            val scale = BLURRED_SHORT_SIDE.toFloat() / min(small.width, small.height)
            small =
                small.scaledTo((small.width * scale).toInt(), (small.height * scale).toInt())
            val width = small.width
            val height = small.height
            val pixels = IntArray(width * height)
            small.getPixels(pixels, 0, width, 0, 0, width, height)
            boxBlur(pixels, width, height, BLUR_RADIUS)
            return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
        }

        private fun Bitmap.scaledTo(
            width: Int,
            height: Int,
        ): Bitmap = Bitmap.createScaledBitmap(this, max(1, width), max(1, height), true)
    }

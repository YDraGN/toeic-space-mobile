package com.toeicspace.android.feature.profile.domain

import androidx.compose.ui.graphics.ImageBitmap

/** A picked photo ready for the avatar editor, upright and small enough to keep in memory. */
class AvatarPhoto(
    val image: ImageBitmap,
    /** The same photo, tiny and blurred, to stretch over the area outside the window. */
    val blurred: ImageBitmap,
)

fun interface AvatarPhotoLoader {
    /** The photo behind the content URI [imageUri], or null when it cannot be read as an image. */
    suspend fun load(imageUri: String): AvatarPhoto?
}

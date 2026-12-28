package com.toeicspace.android.feature.profile.presentation.avatar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.feature.profile.domain.AvatarCrop
import com.toeicspace.android.feature.profile.domain.AvatarPhoto
import com.toeicspace.android.feature.profile.domain.AvatarPhotoLoader
import com.toeicspace.android.feature.profile.domain.CropOffset
import com.toeicspace.android.feature.profile.domain.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface AvatarPhotoState {
    data object Loading : AvatarPhotoState

    data object Unreadable : AvatarPhotoState

    data class Ready(
        val photo: AvatarPhoto,
    ) : AvatarPhotoState
}

data class AvatarCropUiState(
    /** False until a photo is picked, and again once the learner leaves the editor. */
    val isOpen: Boolean = false,
    val photo: AvatarPhotoState = AvatarPhotoState.Loading,
    val crop: AvatarCrop = AvatarCrop(),
    /** Another avatar is still on its way up; this one has to wait. */
    val isUploading: Boolean = false,
) {
    val canFinish: Boolean get() = photo is AvatarPhotoState.Ready && !isUploading
}

/**
 * The step between picking a photo and uploading it. It has three ways out: [onClose] keeps the old
 * avatar, [onUseDefault] takes the new photo as it first appeared, [onConfirm] takes it as adjusted.
 * The picked photo and the adjustments survive the process being killed.
 */
@HiltViewModel
class AvatarCropViewModel
    @Inject
    constructor(
        private val savedState: SavedStateHandle,
        private val photoLoader: AvatarPhotoLoader,
        profileRepository: ProfileRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(AvatarCropUiState())
        val uiState: StateFlow<AvatarCropUiState> = _uiState.asStateFlow()

        private var loading: Job? = null

        init {
            viewModelScope.launch {
                profileRepository.isUploadingAvatar.collect { uploading ->
                    _uiState.update { it.copy(isUploading = uploading) }
                }
            }
            savedState.get<String>(KEY_PHOTO)?.let { open(it, restoredCrop()) }
        }

        /** [imageUri] is the content URI the photo picker returned. */
        fun onPhotoPicked(imageUri: String) {
            savedState[KEY_PHOTO] = imageUri
            open(imageUri, AvatarCrop())
        }

        fun onGesture(
            pan: CropOffset,
            scale: Float,
            turn: Float,
            pivot: CropOffset,
        ) = adjust { transformed(pan = pan, scale = scale, turn = turn, pivot = pivot) }

        /** One step without a drag, for screen readers and switches. */
        fun onNudge(step: CropOffset) = adjust { transformed(pan = step) }

        fun onRotationChange(degrees: Float) = adjust { rotatedTo(degrees) }

        fun onZoomChange(zoom: Float) = adjust { zoomedTo(zoom) }

        fun onClose() {
            loading?.cancel()
            savedState.remove<String>(KEY_PHOTO)
            savedState.remove<FloatArray>(KEY_CROP)
            _uiState.update { AvatarCropUiState(isUploading = it.isUploading) }
        }

        fun onUseDefault(upload: (imageUri: String, crop: AvatarCrop) -> Unit) =
            finish(AvatarCrop(), upload)

        fun onConfirm(upload: (imageUri: String, crop: AvatarCrop) -> Unit) =
            finish(_uiState.value.crop, upload)

        private fun finish(
            crop: AvatarCrop,
            upload: (String, AvatarCrop) -> Unit,
        ) {
            // Closing first also swallows the second tap of a double tap.
            val imageUri = savedState.get<String>(KEY_PHOTO) ?: return
            if (!_uiState.value.canFinish) return
            onClose()
            upload(imageUri, crop)
        }

        private fun open(
            imageUri: String,
            crop: AvatarCrop,
        ) {
            loading?.cancel()
            show(crop) { copy(isOpen = true, photo = AvatarPhotoState.Loading) }
            loading =
                viewModelScope.launch {
                    val photo = photoLoader.load(imageUri)
                    if (photo == null) {
                        _uiState.update { it.copy(photo = AvatarPhotoState.Unreadable) }
                    } else {
                        show(_uiState.value.crop.covering(photo)) {
                            copy(photo = AvatarPhotoState.Ready(photo))
                        }
                    }
                }
        }

        private fun adjust(change: AvatarCrop.() -> AvatarCrop) {
            val state = _uiState.value
            val ready = state.photo as? AvatarPhotoState.Ready ?: return
            show(state.crop.change().covering(ready.photo))
        }

        private fun show(
            crop: AvatarCrop,
            change: AvatarCropUiState.() -> AvatarCropUiState = { this },
        ) {
            savedState[KEY_CROP] =
                floatArrayOf(crop.rotation, crop.zoom, crop.offset.x, crop.offset.y)
            _uiState.update { it.change().copy(crop = crop) }
        }

        private fun restoredCrop(): AvatarCrop {
            val saved = savedState.get<FloatArray>(KEY_CROP) ?: return AvatarCrop()
            val (rotation, zoom, x, y) = saved
            return AvatarCrop(rotation = rotation, zoom = zoom, offset = CropOffset(x, y))
        }

        private fun AvatarCrop.covering(photo: AvatarPhoto) =
            coveringWindow(photo.image.width, photo.image.height)

        private companion object {
            const val KEY_PHOTO = "avatar_crop_photo"
            const val KEY_CROP = "avatar_crop_position"
        }
    }

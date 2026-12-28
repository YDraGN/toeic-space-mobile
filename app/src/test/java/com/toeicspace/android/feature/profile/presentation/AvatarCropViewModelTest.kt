package com.toeicspace.android.feature.profile.presentation

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.colorspace.ColorSpace
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.feature.profile.domain.AvatarCrop
import com.toeicspace.android.feature.profile.domain.AvatarPhoto
import com.toeicspace.android.feature.profile.domain.AvatarPhotoLoader
import com.toeicspace.android.feature.profile.domain.CropOffset
import com.toeicspace.android.feature.profile.domain.UserProfile
import com.toeicspace.android.feature.profile.presentation.avatar.AvatarCropUiState
import com.toeicspace.android.feature.profile.presentation.avatar.AvatarCropViewModel
import com.toeicspace.android.feature.profile.presentation.avatar.AvatarPhotoState
import com.toeicspace.android.testing.FakeProfileRepository
import com.toeicspace.android.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AvatarCropViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val photo = AvatarPhoto(image = FakeImage(900, 1200), blurred = FakeImage(96, 128))
    private val repository = FakeProfileRepository(UserProfile("Minh Anh", "minhanh@example.com"))
    private val uploads = mutableListOf<Pair<String, AvatarCrop>>()
    private val upload = { uri: String, crop: AvatarCrop ->
        uploads += uri to crop
    }

    private fun viewModel(
        savedState: SavedStateHandle = SavedStateHandle(),
        loader: AvatarPhotoLoader = AvatarPhotoLoader { photo },
    ) = AvatarCropViewModel(savedState, loader, repository)

    private fun AvatarCropViewModel.pickAndAdjust(): AvatarCrop {
        onPhotoPicked(PICKED)
        onRotationChange(30f)
        onZoomChange(2f)
        onNudge(CropOffset(x = 0.1f))
        return uiState.value.crop
    }

    @Test
    fun `a picked photo opens the editor at the default position and uploads nothing`() =
        runTest {
            val viewModel = viewModel()
            assertFalse(viewModel.uiState.value.isOpen)

            viewModel.onPhotoPicked(PICKED)

            assertEquals(
                AvatarCropUiState(isOpen = true, photo = AvatarPhotoState.Ready(photo)),
                viewModel.uiState.value,
            )
            assertTrue(uploads.isEmpty())
        }

    @Test
    fun `closing keeps the old avatar`() =
        runTest {
            val viewModel = viewModel()
            viewModel.pickAndAdjust()

            viewModel.onClose()

            assertEquals(AvatarCropUiState(), viewModel.uiState.value)
            viewModel.onConfirm(upload)
            assertTrue(uploads.isEmpty())
        }

    @Test
    fun `cancelling the changes uploads the photo at the default position`() =
        runTest {
            val viewModel = viewModel()
            viewModel.pickAndAdjust()

            viewModel.onUseDefault(upload)

            assertEquals(listOf(PICKED to AvatarCrop()), uploads)
            assertFalse(viewModel.uiState.value.isOpen)
        }

    @Test
    fun `confirming uploads the photo as adjusted, once`() =
        runTest {
            val viewModel = viewModel()
            val adjusted = viewModel.pickAndAdjust()

            viewModel.onConfirm(upload)
            viewModel.onConfirm(upload)

            assertEquals(30f, adjusted.rotation, 0.001f)
            assertEquals(2f, adjusted.zoom, 0.001f)
            assertEquals(0.1f, adjusted.offset.x, 0.001f)
            assertEquals(listOf(PICKED to adjusted), uploads)
            assertFalse(viewModel.uiState.value.isOpen)
        }

    @Test
    fun `pinching moves the same values as the sliders`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onPhotoPicked(PICKED)

            viewModel.onGesture(
                pan = CropOffset(),
                scale = 1.5f,
                turn = 20f,
                pivot = CropOffset(),
            )

            assertEquals(20f, viewModel.uiState.value.crop.rotation, 0.001f)
            assertEquals(1.5f, viewModel.uiState.value.crop.zoom, 0.001f)
        }

    @Test
    fun `the photo cannot be moved out of the window`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onPhotoPicked(PICKED)

            viewModel.onNudge(CropOffset(x = 5f, y = 5f))

            val crop = viewModel.uiState.value.crop
            assertEquals(crop, crop.coveringWindow(900, 1200))
            assertEquals(0.03f, crop.offset.x, 0.001f)
        }

    @Test
    fun `an unreadable photo says so and cannot be uploaded`() =
        runTest {
            val viewModel = viewModel(loader = { null })

            viewModel.onPhotoPicked(PICKED)
            viewModel.onUseDefault(upload)
            viewModel.onConfirm(upload)

            assertEquals(AvatarPhotoState.Unreadable, viewModel.uiState.value.photo)
            assertTrue(uploads.isEmpty())
        }

    @Test
    fun `closing while the photo loads does not bring the editor back`() =
        runTest {
            val slow = CompletableDeferred<AvatarPhoto?>()
            val viewModel = viewModel(loader = { slow.await() })
            viewModel.onPhotoPicked(PICKED)
            viewModel.onConfirm(upload)
            assertEquals(AvatarPhotoState.Loading, viewModel.uiState.value.photo)

            viewModel.onClose()
            slow.complete(photo)

            assertEquals(AvatarCropUiState(), viewModel.uiState.value)
            assertTrue(uploads.isEmpty())
        }

    @Test
    fun `a second pick replaces the first one, even while that still loads`() =
        runTest {
            val slow = CompletableDeferred<AvatarPhoto?>()
            val viewModel = viewModel(loader = { if (it == PICKED) slow.await() else photo })
            viewModel.onPhotoPicked(PICKED)

            viewModel.onPhotoPicked("content://picked/2")
            slow.complete(null)
            viewModel.onConfirm(upload)

            assertEquals(listOf("content://picked/2" to AvatarCrop()), uploads)
        }

    @Test
    fun `a photo picked during an upload waits for it to end`() =
        runTest {
            repository.uploadingAvatar.value = true
            val viewModel = viewModel()
            val adjusted = viewModel.pickAndAdjust()

            viewModel.onConfirm(upload)
            assertTrue(uploads.isEmpty())
            assertTrue(viewModel.uiState.value.isOpen)

            repository.uploadingAvatar.value = false
            viewModel.onConfirm(upload)
            assertEquals(listOf(PICKED to adjusted), uploads)
        }

    @Test
    fun `the photo and its position survive the process being killed`() =
        runTest {
            val savedState = SavedStateHandle()
            val adjusted = viewModel(savedState).pickAndAdjust()

            val restored = viewModel(savedState)

            assertTrue(restored.uiState.value.isOpen)
            assertEquals(adjusted.rotation, restored.uiState.value.crop.rotation, 0.001f)
            assertEquals(adjusted.zoom, restored.uiState.value.crop.zoom, 0.001f)
            assertEquals(adjusted.offset.x, restored.uiState.value.crop.offset.x, 0.001f)

            restored.onClose()
            assertFalse(viewModel(savedState).uiState.value.isOpen)
        }

    /** Only its size matters here; a real bitmap needs a device. */
    private class FakeImage(
        override val width: Int,
        override val height: Int,
    ) : ImageBitmap {
        override val colorSpace: ColorSpace = ColorSpaces.Srgb
        override val hasAlpha = false
        override val config = ImageBitmapConfig.Argb8888

        override fun readPixels(
            buffer: IntArray,
            startX: Int,
            startY: Int,
            width: Int,
            height: Int,
            bufferOffset: Int,
            stride: Int,
        ) = Unit

        override fun prepareToDraw() = Unit
    }

    private companion object {
        const val PICKED = "content://picked/1"
    }
}

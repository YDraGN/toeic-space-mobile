package com.toeicspace.android.feature.profile.presentation.avatar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LightToeicColors
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.profile.domain.AvatarCrop
import com.toeicspace.android.feature.profile.domain.AvatarPhoto
import com.toeicspace.android.feature.profile.domain.CropOffset
import com.toeicspace.android.feature.profile.domain.PhotoPlacement
import kotlin.math.roundToInt

private val FrameShape = RoundedCornerShape(22.dp)
private val RingWidth = 3.dp
private const val DIM_ALPHA = 0.42f
private const val INNER_EDGE_ALPHA = 0.55f
private const val PERCENT = 100

/** How far one accessibility action moves the photo, as a part of the frame. */
private const val NUDGE = 0.05f

/** The square with the photo: sharp inside the round window, blurred and dimmed around it. */
@Composable
internal fun AvatarCropFrame(
    photo: AvatarPhotoState,
    crop: AvatarCrop,
    size: Dp,
    onGesture: (pan: CropOffset, scale: Float, turn: Float, pivot: CropOffset) -> Unit,
    onNudge: (CropOffset) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .size(size)
                .clip(FrameShape)
                .background(LocalToeicColors.current.grid)
                .border(Dimens.strokeThin, CardBorder, FrameShape),
        contentAlignment = Alignment.Center,
    ) {
        when (photo) {
            AvatarPhotoState.Loading -> {
                val description = stringResource(R.string.avatar_crop_cd_loading)
                CircularProgressIndicator(
                    color = AccentBlue,
                    modifier = Modifier.semantics { contentDescription = description },
                )
            }
            AvatarPhotoState.Unreadable ->
                Text(
                    text = stringResource(R.string.account_info_error_avatar_image),
                    style = AppTextStyles.ReadingBody,
                    color = OceanicInk,
                    textAlign = TextAlign.Center,
                    modifier =
                        Modifier
                            .padding(Spacing.lg)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                )
            is AvatarPhotoState.Ready ->
                PhotoCanvas(
                    photo = photo.photo,
                    crop = crop,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .movable(onGesture)
                            .movableWithoutDragging(crop, onNudge),
                )
        }
    }
}

@Composable
private fun PhotoCanvas(
    photo: AvatarPhoto,
    crop: AvatarCrop,
    modifier: Modifier = Modifier,
) {
    // Navy in both themes, like the photo it lies on.
    val navy = LightToeicColors.ink
    Canvas(modifier = modifier) {
        val diameter = size.width * AvatarCrop.CIRCLE_FRACTION
        val photoSize = IntSize(photo.image.width, photo.image.height)
        val placement = crop.placement(photoSize.width, photoSize.height, diameter)

        drawPhoto(photo.blurred, photoSize, placement)
        drawRect(navy.copy(alpha = DIM_ALPHA))
        val window = Path().apply { addOval(Rect(center, diameter / 2)) }
        clipPath(window) { drawPhoto(photo.image, photoSize, placement) }

        val ring = RingWidth.toPx()
        val outline = Dimens.strokeThin.toPx()
        val innerEdge = Dimens.strokeSoft.toPx()
        val radius = diameter / 2
        drawCircle(navy, radius + outline / 2, style = Stroke(outline))
        drawCircle(OnHero, radius - ring / 2, style = Stroke(ring))
        drawCircle(
            color = navy.copy(alpha = INNER_EDGE_ALPHA),
            radius = radius - ring - innerEdge / 2,
            style = Stroke(innerEdge),
        )
    }
}

/** Draws [image] stretched to [photoSize], then placed; the blurred copy lands on the sharp one. */
private fun DrawScope.drawPhoto(
    image: ImageBitmap,
    photoSize: IntSize,
    placement: PhotoPlacement,
) {
    withTransform({
        translate(center.x + placement.centerX, center.y + placement.centerY)
        rotate(placement.rotation, pivot = Offset.Zero)
        scale(placement.scale, placement.scale, pivot = Offset.Zero)
        translate(-photoSize.width / 2f, -photoSize.height / 2f)
    }) {
        drawImage(image = image, dstSize = photoSize)
    }
}

/**
 * One finger drags, two also turn and zoom. The gesture starts without the usual slop and keeps
 * every movement, so the sheet around it neither scrolls nor closes under the finger.
 */
@Composable
private fun Modifier.movable(
    onGesture: (pan: CropOffset, scale: Float, turn: Float, pivot: CropOffset) -> Unit,
): Modifier {
    val currentOnGesture by rememberUpdatedState(onGesture)
    return pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false).consume()
            do {
                val event = awaitPointerEvent()
                val frame = size.width.toFloat()
                val centroid = event.calculateCentroid(useCurrent = false)
                if (centroid != Offset.Unspecified && frame > 0f) {
                    val pan = event.calculatePan()
                    currentOnGesture(
                        CropOffset(pan.x / frame, pan.y / frame),
                        event.calculateZoom(),
                        event.calculateRotation(),
                        CropOffset(centroid.x / frame - 0.5f, centroid.y / frame - 0.5f),
                    )
                }
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }
}

/** The same moves as actions of a screen reader or a switch. */
@Composable
private fun Modifier.movableWithoutDragging(
    crop: AvatarCrop,
    onNudge: (CropOffset) -> Unit,
): Modifier {
    val description = stringResource(R.string.avatar_crop_cd_frame)
    val position =
        stringResource(
            R.string.avatar_crop_cd_position,
            (crop.offset.x * PERCENT).roundToInt(),
            (crop.offset.y * PERCENT).roundToInt(),
        )
    val moves =
        listOf(
            stringResource(R.string.avatar_crop_action_move_left) to CropOffset(x = -NUDGE),
            stringResource(R.string.avatar_crop_action_move_right) to CropOffset(x = NUDGE),
            stringResource(R.string.avatar_crop_action_move_up) to CropOffset(y = -NUDGE),
            stringResource(R.string.avatar_crop_action_move_down) to CropOffset(y = NUDGE),
        )
    return semantics {
        contentDescription = description
        stateDescription = position
        customActions =
            moves.map { (label, step) ->
                CustomAccessibilityAction(label) {
                    onNudge(step)
                    true
                }
            }
    }
}

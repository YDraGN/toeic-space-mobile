package com.toeicspace.android.feature.profile.presentation.avatar

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SheetButtons
import com.toeicspace.android.core.ui.components.SheetPage
import com.toeicspace.android.core.ui.components.SheetTitle
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicSheet
import com.toeicspace.android.core.ui.components.ToeicSlider
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.AvatarBrush
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.hardShadow
import com.toeicspace.android.feature.profile.domain.AvatarCrop
import com.toeicspace.android.feature.profile.domain.AvatarPhoto
import com.toeicspace.android.feature.profile.domain.CropOffset
import kotlin.math.roundToInt

private val PhoneFrame = 282.dp
private val WideFrame = 430.dp
private val TallFrame = 470.dp
private val MinFrame = 200.dp
private val WideCardWidth = 940.dp
private val TallCardWidth = 570.dp
private val CardShape = RoundedCornerShape(28.dp)

/** Everything but the photo in the tall card, so the photo gives way when the window is short. */
private val TallCardControls = 420.dp
private val LabelIconSize = 18.dp
private const val PERCENT = 100
private const val MAX_ZOOM_PERCENT = 200

/** Everything the editor can ask for, so previews can pass no-ops in one go. */
internal data class AvatarCropActions(
    val onGesture: (CropOffset, Float, Float, CropOffset) -> Unit = { _, _, _, _ -> },
    val onNudge: (CropOffset) -> Unit = {},
    val onRotationChange: (Float) -> Unit = {},
    val onZoomChange: (Float) -> Unit = {},
    val onClose: () -> Unit = {},
    val onUseDefault: () -> Unit = {},
    val onConfirm: () -> Unit = {},
)

/**
 * The avatar editor, shown over the current screen from the moment a photo is picked. [onCropped]
 * gets the photo and the part to upload; it is not called when the learner keeps the old avatar.
 */
@Composable
internal fun AvatarCropRoute(
    viewModel: AvatarCropViewModel,
    onCropped: (imageUri: String, crop: AvatarCrop) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    if (!state.isOpen) return
    AvatarCropSheet(
        state = state,
        actions =
            AvatarCropActions(
                onGesture = viewModel::onGesture,
                onNudge = viewModel::onNudge,
                onRotationChange = viewModel::onRotationChange,
                onZoomChange = viewModel::onZoomChange,
                onClose = viewModel::onClose,
                onUseDefault = { viewModel.onUseDefault(onCropped) },
                onConfirm = { viewModel.onConfirm(onCropped) },
            ),
    )
}

/** A bottom sheet on phones, a card in the middle of the window on tablets. */
@Composable
private fun AvatarCropSheet(
    state: AvatarCropUiState,
    actions: AvatarCropActions,
) {
    if (currentWindowWidth().isAtLeastMedium) {
        val window = LocalWindowInfo.current.containerSize
        Dialog(
            onDismissRequest = actions.onClose,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            if (window.width > window.height) {
                WideCropCard(state = state, actions = actions)
            } else {
                TallCropCard(state = state, actions = actions)
            }
        }
    } else {
        ToeicSheet(onDismiss = actions.onClose) {
            CropColumn(state = state, actions = actions, frame = PhoneFrame)
        }
    }
}

@Composable
private fun CropColumn(
    state: AvatarCropUiState,
    actions: AvatarCropActions,
    frame: Dp,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        CropHeader(onClose = actions.onClose)
        CropFrame(state = state, actions = actions, size = frame)
        CropSliders(state = state, actions = actions)
        CropFooter(state = state, actions = actions)
    }
}

/** Portrait tablets: the phone's order, with a larger photo. */
@Composable
private fun TallCropCard(
    state: AvatarCropUiState,
    actions: AvatarCropActions,
) {
    CropCard(maxWidth = TallCardWidth) { availableWidth, availableHeight ->
        val frame =
            min(TallFrame, min(availableWidth, availableHeight - TallCardControls))
                .coerceAtLeast(MinFrame)
        Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
            CropColumn(state = state, actions = actions, frame = frame)
        }
    }
}

/** Landscape tablets: the photo on the left, everything else beside it. */
@Composable
private fun WideCropCard(
    state: AvatarCropUiState,
    actions: AvatarCropActions,
) {
    CropCard(maxWidth = WideCardWidth) { availableWidth, availableHeight ->
        val frame =
            min(WideFrame, min(availableWidth / 2, availableHeight)).coerceAtLeast(MinFrame)
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CropFrame(state = state, actions = actions, size = frame)
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = frame)
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                CropHeader(onClose = actions.onClose)
                CropSliders(state = state, actions = actions)
                CropFooter(state = state, actions = actions)
            }
        }
    }
}

@Composable
private fun CropCard(
    maxWidth: Dp,
    content: @Composable (availableWidth: Dp, availableHeight: Dp) -> Unit,
) {
    Box(
        modifier =
            Modifier
                .padding(Spacing.md)
                .widthIn(max = maxWidth)
                .hardShadow(CardShape)
                .clip(CardShape)
                .background(CardSurface)
                .border(Dimens.strokeThin, CardBorder, CardShape)
                .padding(Spacing.lg),
    ) {
        BoxWithConstraints { content(this.maxWidth, this.maxHeight) }
    }
}

@Composable
private fun CropHeader(onClose: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            SheetTitle(text = stringResource(R.string.avatar_crop_title))
            Text(
                text = stringResource(R.string.avatar_crop_body_drag),
                style = AppTextStyles.ReadingBody,
                color = InkSoft,
            )
        }
        ToeicIconButton(
            onClick = onClose,
            contentDescription = stringResource(R.string.avatar_crop_cd_close),
        ) {
            Icon(painter = painterResource(R.drawable.ic_x), contentDescription = null)
        }
    }
}

@Composable
private fun CropFrame(
    state: AvatarCropUiState,
    actions: AvatarCropActions,
    size: Dp,
) {
    AvatarCropFrame(
        photo = state.photo,
        crop = state.crop,
        size = size,
        onGesture = actions.onGesture,
        onNudge = actions.onNudge,
    )
}

@Composable
private fun CropSliders(
    state: AvatarCropUiState,
    actions: AvatarCropActions,
) {
    val enabled = state.photo is AvatarPhotoState.Ready
    val degrees = state.crop.rotation.roundToInt()
    val percent = ((state.crop.zoom - AvatarCrop.MIN_ZOOM) * PERCENT).roundToInt()
    val halfTurn = AvatarCrop.MAX_ROTATION.roundToInt()
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        LabeledSlider(
            iconRes = R.drawable.ic_rotate_cw,
            label = stringResource(R.string.avatar_crop_label_rotation),
            valueText = stringResource(R.string.avatar_crop_label_degrees, degrees),
            valueDescription = stringResource(R.string.avatar_crop_cd_degrees, degrees),
            scaleTexts =
                listOf(-halfTurn, 0, halfTurn).map {
                    stringResource(R.string.avatar_crop_label_degrees, it)
                },
        ) { label, valueDescription ->
            ToeicSlider(
                value = state.crop.rotation,
                onValueChange = { actions.onRotationChange(it.roundToInt().toFloat()) },
                valueRange = -AvatarCrop.MAX_ROTATION..AvatarCrop.MAX_ROTATION,
                contentDescription = label,
                valueDescription = valueDescription,
                enabled = enabled,
                fillsFromMiddle = true,
            )
        }
        LabeledSlider(
            iconRes = R.drawable.ic_search,
            label = stringResource(R.string.avatar_crop_label_zoom),
            valueText = stringResource(R.string.avatar_crop_label_percent, percent),
            valueDescription = stringResource(R.string.avatar_crop_label_percent, percent),
            scaleTexts =
                listOf(0, MAX_ZOOM_PERCENT / 2, MAX_ZOOM_PERCENT).map {
                    stringResource(R.string.avatar_crop_label_percent, it)
                },
        ) { label, valueDescription ->
            ToeicSlider(
                value = state.crop.zoom,
                onValueChange = { actions.onZoomChange((it * PERCENT).roundToInt() / 100f) },
                valueRange = AvatarCrop.MIN_ZOOM..AvatarCrop.MAX_ZOOM,
                contentDescription = label,
                valueDescription = valueDescription,
                enabled = enabled,
            )
        }
    }
}

/** The texts are for the eye only: the slider itself tells a screen reader the same. */
@Composable
private fun LabeledSlider(
    @DrawableRes iconRes: Int,
    label: String,
    valueText: String,
    valueDescription: String,
    scaleTexts: List<String>,
    slider: @Composable (label: String, valueDescription: String) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = AccentBlue,
                modifier = Modifier.size(LabelIconSize),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = OceanicInk,
                modifier = Modifier.weight(1f),
            )
            Text(text = valueText, style = AppTextStyles.CourseTitle, color = AccentBlue)
        }
        slider(label, valueDescription)
        Row(modifier = Modifier.clearAndSetSemantics {}.padding(horizontal = Spacing.xs)) {
            val aligns = listOf(TextAlign.Start, TextAlign.Center, TextAlign.End)
            scaleTexts.zip(aligns).forEach { (text, align) ->
                Text(
                    text = text,
                    style = AppTextStyles.Caption,
                    color = InkSoft,
                    textAlign = align,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun CropFooter(
    state: AvatarCropUiState,
    actions: AvatarCropActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        Text(
            text = stringResource(R.string.avatar_crop_body_cancel),
            style = AppTextStyles.Caption,
            color = InkSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        SheetButtons { buttonModifier ->
            SecondaryButton(
                text = stringResource(R.string.avatar_crop_action_cancel),
                onClick = actions.onUseDefault,
                enabled = state.canFinish,
                modifier = buttonModifier,
            )
            PrimaryButton(
                text = stringResource(R.string.avatar_crop_action_confirm),
                onClick = actions.onConfirm,
                enabled = state.canFinish,
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSm),
                    )
                },
                modifier = buttonModifier,
            )
        }
    }
}

/** The design's sample: a 3:4 portrait of Oysteic. */
@Composable
private fun samplePhotoState(): AvatarPhotoState {
    val mascot = ImageBitmap.imageResource(R.drawable.oy2_hello)
    return remember(mascot) {
        AvatarPhotoState.Ready(
            AvatarPhoto(
                image = samplePhoto(mascot, IntSize(width = 600, height = 800)),
                // Few enough pixels to look blurred once stretched.
                blurred = samplePhoto(mascot, IntSize(width = 30, height = 40)),
            ),
        )
    }
}

private fun samplePhoto(
    mascot: ImageBitmap,
    size: IntSize,
): ImageBitmap =
    ImageBitmap(size.width, size.height).also { target ->
        val side = size.width * 3 / 4
        CanvasDrawScope().draw(
            density = Density(1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = Canvas(target),
            size = size.toSize(),
        ) {
            drawRect(AvatarBrush)
            drawImage(
                image = mascot,
                dstOffset = IntOffset((size.width - side) / 2, (size.height - side) / 2),
                dstSize = IntSize(side, side),
            )
        }
    }

private val AdjustedCrop =
    AvatarCrop(rotation = -30f, zoom = 1.4f, offset = CropOffset(x = 0.1f, y = 0.05f))

@Composable
private fun AvatarCropPhonePreview(
    photo: AvatarPhotoState,
    crop: AvatarCrop = AvatarCrop(),
) {
    PreviewTheme {
        SheetPage(mascotResId = null) {
            CropColumn(
                state = AvatarCropUiState(isOpen = true, photo = photo, crop = crop),
                actions = AvatarCropActions(),
                frame = PhoneFrame,
            )
        }
    }
}

@ScreenPreviews
@Composable
private fun AvatarCropSheetPreview() {
    AvatarCropPhonePreview(photo = samplePhotoState())
}

@Preview(name = "Adjusted", widthDp = 390, heightDp = 844)
@Composable
private fun AvatarCropSheetAdjustedPreview() {
    AvatarCropPhonePreview(photo = samplePhotoState(), crop = AdjustedCrop)
}

@Preview(name = "Loading", widthDp = 390, heightDp = 844)
@Composable
private fun AvatarCropSheetLoadingPreview() {
    AvatarCropPhonePreview(photo = AvatarPhotoState.Loading)
}

@Preview(name = "Unreadable", widthDp = 390, heightDp = 844)
@Composable
private fun AvatarCropSheetUnreadablePreview() {
    AvatarCropPhonePreview(photo = AvatarPhotoState.Unreadable)
}

@Preview(name = "Light", widthDp = 1280, heightDp = 800)
@Preview(name = "Dark", widthDp = 1280, heightDp = 800, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun AvatarCropSheetTabletLandscapePreview() {
    PreviewTheme {
        WideCropCard(
            state = AvatarCropUiState(isOpen = true, photo = samplePhotoState()),
            actions = AvatarCropActions(),
        )
    }
}

@Preview(name = "Light", widthDp = 800, heightDp = 1280)
@Preview(name = "Dark", widthDp = 800, heightDp = 1280, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun AvatarCropSheetTabletPortraitPreview() {
    PreviewTheme {
        TallCropCard(
            state = AvatarCropUiState(isOpen = true, photo = samplePhotoState()),
            actions = AvatarCropActions(),
        )
    }
}

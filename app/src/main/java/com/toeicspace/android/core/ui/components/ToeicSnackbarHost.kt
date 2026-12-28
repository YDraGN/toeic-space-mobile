package com.toeicspace.android.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceShapes
import com.toeicspace.android.core.ui.theme.hardShadow

/** What a snackbar reports: a plain note, something done, or something that failed. */
enum class ToeicSnackbarTone(
    @get:DrawableRes internal val iconRes: Int,
) {
    INFO(R.drawable.ic_info),
    SUCCESS(R.drawable.ic_check),
    ERROR(R.drawable.ic_x),
}

private class ToeicSnackbarVisuals(
    override val message: String,
    val tone: ToeicSnackbarTone,
) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction = false
    override val duration = SnackbarDuration.Short
}

/** [SnackbarHostState.showSnackbar] with a color and icon that say how it went. */
suspend fun SnackbarHostState.showSnackbar(
    message: String,
    tone: ToeicSnackbarTone,
): SnackbarResult = showSnackbar(ToeicSnackbarVisuals(message, tone))

/** Shows the messages of [hostState] as outlined notes standing on a lip, like the buttons. */
@Composable
fun ToeicSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        ToeicSnackbar(
            message = data.visuals.message,
            tone = (data.visuals as? ToeicSnackbarVisuals)?.tone ?: ToeicSnackbarTone.INFO,
            actionLabel = data.visuals.actionLabel,
            onAction = data::performAction,
        )
    }
}

@Composable
private fun ToeicSnackbar(
    message: String,
    tone: ToeicSnackbarTone,
    actionLabel: String?,
    onAction: () -> Unit,
) {
    val colors = LocalToeicColors.current
    val tagTone =
        when (tone) {
            ToeicSnackbarTone.INFO -> colors.sky
            ToeicSnackbarTone.SUCCESS -> colors.mint
            ToeicSnackbarTone.ERROR -> colors.blush
        }
    val shape = ToeicSpaceShapes.small
    Row(
        modifier =
            Modifier
                .padding(horizontal = Spacing.md, vertical = Spacing.smd)
                .widthIn(max = Dimens.formMaxWidth)
                .fillMaxWidth()
                .hardShadow(shape, offsetX = 0.dp, offsetY = ButtonLip, color = colors.buttonShadow)
                .background(tagTone.container, shape)
                .border(Dimens.strokeThin, colors.line, shape)
                .heightIn(min = Dimens.buttonHeight)
                .padding(horizontal = Spacing.md, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(id = tone.iconRes),
            contentDescription = null,
            tint = tagTone.content,
            modifier = Modifier.size(Dimens.iconSm),
        )
        Text(
            text = message,
            style = MaterialTheme.typography.titleSmall,
            color = tagTone.content,
            modifier = Modifier.weight(1f).padding(vertical = Spacing.sm),
        )
        if (actionLabel != null) {
            TextButton(onClick = onAction) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@ThemePreviews
@Composable
private fun ToeicSnackbarPreview() {
    PreviewTheme {
        Column {
            ToeicSnackbar("Đã lưu vào sổ từ", ToeicSnackbarTone.SUCCESS, null, onAction = {})
            ToeicSnackbar("Chưa lưu được", ToeicSnackbarTone.ERROR, "Thử lại", onAction = {})
            ToeicSnackbar("Đã xóa “vendor”", ToeicSnackbarTone.INFO, "Hoàn tác", onAction = {})
        }
    }
}

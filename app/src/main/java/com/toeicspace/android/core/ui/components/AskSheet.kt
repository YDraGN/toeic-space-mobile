package com.toeicspace.android.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.Spacing

/**
 * A question before something that is hard to undo, asked by Oysteic from the bottom of the screen.
 * Closing the sheet means no.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AskSheet(
    title: String,
    body: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    @DrawableRes mascotResId: Int = R.drawable.oy2_confused,
    isDestructive: Boolean = false,
    isBusy: Boolean = false,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CardSurface,
    ) {
        AskContent(
            title = title,
            body = body,
            mascotResId = mascotResId,
            buttons = {
                SecondaryButton(
                    text = dismissText,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                PrimaryButton(
                    text = confirmText,
                    onClick = onConfirm,
                    isDestructive = isDestructive,
                    isLoading = isBusy,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            },
        )
    }
}

@Composable
private fun AskContent(
    title: String,
    body: String,
    @DrawableRes mascotResId: Int,
    buttons: @Composable RowScope.() -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.md)
                .padding(bottom = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        MascotView(mascotResId = mascotResId, size = Dimens.mascotMd, isFloating = false)
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = OceanicInk,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = body,
            style = AppTextStyles.ReadingBody,
            color = InkSoft,
            textAlign = TextAlign.Center,
        )
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            content = buttons,
        )
    }
}

@ThemePreviews
@Composable
private fun AskSheetPreview() {
    PreviewTheme {
        AskContent(
            title = "Dừng lưu từ?",
            body = "Những từ đã lưu vẫn ở trong sổ, phần còn lại sẽ không được thêm.",
            mascotResId = R.drawable.oy2_waiting,
        ) {
            SecondaryButton(text = "Ở lại", onClick = {}, modifier = Modifier.weight(1f))
            PrimaryButton(
                text = "Dừng và thoát",
                onClick = {},
                isDestructive = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

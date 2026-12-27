package com.toeicspace.android.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.InkSoft

/**
 * A question before something that is hard to undo, asked by Oysteic from the bottom of the screen.
 * Closing the sheet means no. [extra] goes under the body, for a count worth a second look.
 */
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
    extra: @Composable ColumnScope.() -> Unit = {},
) {
    ToeicSheet(onDismiss = onDismiss, mascotResId = mascotResId, isBusy = isBusy) {
        AskBody(title = title, body = body)
        extra()
        SheetButtons { buttonModifier ->
            SecondaryButton(
                text = dismissText,
                onClick = onDismiss,
                enabled = !isBusy,
                modifier = buttonModifier,
            )
            PrimaryButton(
                text = confirmText,
                onClick = onConfirm,
                isDestructive = isDestructive,
                isLoading = isBusy,
                modifier = buttonModifier,
            )
        }
    }
}

@Composable
fun AskBody(
    title: String,
    body: String,
) {
    SheetTitle(text = title, textAlign = TextAlign.Center)
    Text(
        text = body,
        style = AppTextStyles.ReadingBody,
        color = InkSoft,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@ThemePreviews
@Composable
private fun AskSheetPreview() {
    PreviewTheme {
        SheetPage(mascotResId = R.drawable.oy2_waiting) {
            AskBody(
                title = "Dừng lưu từ?",
                body = "Những từ đã lưu vẫn ở trong sổ, phần còn lại sẽ không được thêm.",
            )
            SheetButtons { buttonModifier ->
                SecondaryButton(text = "Ở lại", onClick = {}, modifier = buttonModifier)
                PrimaryButton(
                    text = "Dừng và thoát",
                    onClick = {},
                    isDestructive = true,
                    modifier = buttonModifier,
                )
            }
        }
    }
}

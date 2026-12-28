package com.toeicspace.android.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SubtleBorder

private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val MascotOverlap = 24.dp

/**
 * The app's bottom sheet: a white page with an outline. With [mascotResId] Oysteic sits on its top
 * edge, otherwise it has a grip. While [isBusy] it cannot be dragged away. A long page scrolls; its
 * [footer], such as the button that confirms a choice, stays in reach below.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToeicSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes mascotResId: Int? = null,
    isBusy: Boolean = false,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val busy by rememberUpdatedState(isBusy)
    ModalBottomSheet(
        onDismissRequest = { if (!busy) onDismiss() },
        sheetState =
            rememberModalBottomSheetState(
                skipPartiallyExpanded = true,
                confirmValueChange = { !busy || it != SheetValue.Hidden },
            ),
        containerColor = Color.Transparent,
        dragHandle = null,
        contentWindowInsets = { WindowInsets.statusBars },
    ) {
        SheetPage(
            mascotResId = mascotResId,
            modifier = modifier,
            footer = footer,
            content = content,
        )
    }
}

@Composable
internal fun SheetPage(
    @DrawableRes mascotResId: Int?,
    modifier: Modifier = Modifier,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val mascotSize = Dimens.mascotMd
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier =
                Modifier
                    .padding(top = if (mascotResId == null) 0.dp else mascotSize - MascotOverlap)
                    .fillMaxWidth()
                    .clip(SheetShape)
                    .background(CardSurface)
                    .border(Dimens.strokeThin, CardBorder, SheetShape)
                    .imePadding()
                    .navigationBarsPadding(),
        ) {
            Column(
                modifier =
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Spacing.md)
                        .padding(top = if (mascotResId == null) Spacing.smd else MascotOverlap)
                        .padding(bottom = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.smd),
            ) {
                if (mascotResId == null) Grip() else Spacer(Modifier.height(Spacing.xs))
                content()
            }
            if (footer != null) {
                HorizontalDivider(thickness = Dimens.borderHairline, color = SubtleBorder)
                Column(
                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.smd),
                    content = footer,
                )
            }
        }
        mascotResId?.let { MascotView(mascotResId = it, size = mascotSize, isFloating = false) }
    }
}

@Composable
private fun ColumnScope.Grip() {
    Box(
        modifier =
            Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 44.dp, height = 4.dp)
                .background(SubtleBorder, CircleShape),
    )
}

@Composable
fun SheetTitle(
    text: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        color = OceanicInk,
        textAlign = textAlign,
        modifier = modifier.fillMaxWidth().semantics { heading() },
    )
}

/** Two buttons of one height side by side: the way back first, the action second. */
@Composable
fun SheetButtons(content: @Composable RowScope.(Modifier) -> Unit) {
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) { content(Modifier.weight(1f).fillMaxHeight()) }
}

@ThemePreviews
@Composable
private fun ToeicSheetPreview() {
    PreviewTheme {
        SheetPage(mascotResId = null) {
            SheetTitle(text = "Đổi tên thư mục")
            ToeicTextField(value = "Du lịch", onValueChange = {}, label = "Tên thư mục")
        }
    }
}

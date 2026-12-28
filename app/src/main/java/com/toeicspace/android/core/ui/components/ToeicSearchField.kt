package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.Spacing

private val SearchFieldHeight = 48.dp

/** The colours and the frame of a [ToeicSearchField]; newspaper pages bring their own. */
data class SearchFieldLook(
    val background: Color,
    val border: BorderStroke,
    val ink: Color,
    val inkSoft: Color,
    val cursor: Color,
    val shape: Shape,
)

@Composable
private fun defaultLook() =
    SearchFieldLook(
        background = CardSurface,
        border = BorderStroke(Dimens.strokeThin, CardBorder),
        ink = OceanicInk,
        inkSoft = InkSoft,
        cursor = MaterialTheme.colorScheme.primary,
        shape = MaterialTheme.shapes.small,
    )

/**
 * Search box with a clear key. [onSearch] answers the keyboard's search key, for lists that wait a
 * moment while the learner types. A box opened from a search key takes the focus with [autoFocus].
 */
@Composable
fun ToeicSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
    autoFocus: Boolean = false,
    look: SearchFieldLook = defaultLook(),
    testTag: String = TestTags.SEARCH_FIELD,
) {
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(autoFocus) { if (autoFocus) focusRequester.requestFocus() }
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = look.ink),
        cursorBrush = SolidColor(look.cursor),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions =
            KeyboardActions(onSearch = {
                onSearch()
                focusManager.clearFocus()
            }),
        modifier = modifier.focusRequester(focusRequester).testTag(testTag),
        decorationBox = { innerTextField ->
            Surface(shape = look.shape, color = look.background, border = look.border) {
                Row(
                    modifier =
                        Modifier
                            .heightIn(min = SearchFieldHeight)
                            .padding(start = Spacing.md, end = Spacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = look.inkSoft,
                        modifier = Modifier.size(Dimens.iconSm),
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = look.inkSoft,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_x),
                                contentDescription =
                                    stringResource(R.string.common_cd_clear_search),
                                tint = look.inkSoft,
                                modifier = Modifier.size(Dimens.iconSm),
                            )
                        }
                    }
                }
            }
        },
    )
}

/** The key in a page header that opens and closes the page's [ToeicSearchField]. */
@Composable
fun SearchToggleKey(
    isOpen: Boolean,
    onToggle: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    ToeicIconButton(
        onClick = onToggle,
        contentDescription =
            if (isOpen) stringResource(R.string.common_cd_close_search) else contentDescription,
        modifier = modifier.testTag(TestTags.SEARCH_TOGGLE),
    ) {
        Icon(
            painter = painterResource(if (isOpen) R.drawable.ic_x else R.drawable.ic_search),
            contentDescription = null,
        )
    }
}

@ThemePreviews
@Composable
private fun ToeicSearchFieldPreview() {
    PreviewTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            ToeicSearchField(query = "", onQueryChange = {}, placeholder = "Tìm video")
            ToeicSearchField(query = "coffee", onQueryChange = {}, placeholder = "Tìm video")
            SearchToggleKey(isOpen = false, onToggle = {}, contentDescription = "Tìm video")
        }
    }
}

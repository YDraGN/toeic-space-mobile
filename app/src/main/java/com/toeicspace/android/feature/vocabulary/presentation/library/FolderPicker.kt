package com.toeicspace.android.feature.vocabulary.presentation.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.vocabulary.domain.LibraryFolder

/** Where a word goes: one row with the chosen folder, which opens the list of them. */
@Composable
internal fun FolderPicker(
    folders: List<LibraryFolder>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val none = stringResource(R.string.library_label_no_folder)
    val shape = MaterialTheme.shapes.small
    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.buttonHeight)
                    .clip(shape)
                    .background(CardSurface)
                    .border(Dimens.strokeThin, CardBorder, shape)
                    .clickable(role = Role.DropdownList) { isOpen = true }
                    .padding(horizontal = Spacing.smd, vertical = Spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_file_text),
                contentDescription = null,
                tint = OceanicInk,
                modifier = Modifier.size(Dimens.iconSm),
            )
            Text(
                text = stringResource(R.string.library_label_folder),
                style = MaterialTheme.typography.bodyMedium,
                color = InkSoft,
            )
            Text(
                text = folders.firstOrNull { it.id == selectedId }?.name ?: none,
                style = MaterialTheme.typography.titleSmall,
                color = OceanicInk,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painter = painterResource(R.drawable.ic_chevron_down),
                contentDescription = null,
                tint = OceanicInk,
                modifier = Modifier.size(Dimens.iconSm),
            )
        }
        DropdownMenu(
            expanded = isOpen,
            onDismissRequest = { isOpen = false },
            shape = shape,
            containerColor = CardSurface,
            border = BorderStroke(Dimens.strokeThin, CardBorder),
        ) {
            (listOf(null to none) + folders.map { it.id to it.name }).forEach { (id, name) ->
                val isSelected = id == selectedId
                DropdownMenuItem(
                    text = { Text(text = name, style = MaterialTheme.typography.titleSmall) },
                    onClick = {
                        isOpen = false
                        onSelect(id)
                    },
                    trailingIcon = {
                        if (isSelected) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                tint = AccentBlue,
                                modifier = Modifier.size(Dimens.iconSm),
                            )
                        }
                    },
                    modifier = Modifier.semantics { selected = isSelected },
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun FolderPickerPreview() {
    PreviewTheme {
        FolderPicker(
            folders = listOf(LibraryFolder("f1", "Văn phòng", wordCount = 4)),
            selectedId = "f1",
            onSelect = {},
            modifier = Modifier.padding(Spacing.md),
        )
    }
}

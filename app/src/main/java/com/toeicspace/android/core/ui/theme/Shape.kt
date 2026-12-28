package com.toeicspace.android.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Small tiles, then buttons and fields, cards, and the page sheet. */
val ToeicSpaceShapes =
    Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(15.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(20.dp),
        extraLarge = RoundedCornerShape(26.dp),
    )

val PillShape = RoundedCornerShape(percent = 50)

/** The page under a scene, and bottom sheets: only the top corners are round. */
val SheetShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)

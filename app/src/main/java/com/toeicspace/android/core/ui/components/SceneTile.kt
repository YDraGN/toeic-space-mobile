package com.toeicspace.android.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceShapes
import com.toeicspace.android.core.ui.theme.hardShadow

private val PictureHeight = 80.dp
private const val DARK_DIM_ALPHA = 0.35f

/** Past this font scale two tiles side by side leave no room for whole words. */
private const val ONE_COLUMN_FONT_SCALE = 1.4f

/** What a [SceneTile] shows: a place, the icon of the game played there, its name and a line. */
data class SceneTileContent(
    val title: String,
    val body: String,
    @param:DrawableRes val pictureRes: Int,
    @param:DrawableRes val iconRes: Int,
    val tone: TagTone,
    val onClick: () -> Unit,
)

/** A painted picture that fills its place, dimmed in the dark theme. */
@Composable
fun ScenePicture(
    @DrawableRes pictureRes: Int,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.BottomCenter,
) {
    val colors = LocalToeicColors.current
    Box(modifier = modifier) {
        Image(
            painter = painterResource(id = pictureRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = alignment,
            modifier = Modifier.matchParentSize(),
        )
        if (colors.isDark) {
            Box(
                modifier =
                    Modifier.matchParentSize().background(
                        colors.page.copy(alpha = DARK_DIM_ALPHA),
                    ),
            )
        }
    }
}

/** An island to go to: its picture with an icon on it, then the name and a short line. */
@Composable
fun SceneTile(
    content: SceneTileContent,
    modifier: Modifier = Modifier,
) {
    val colors = LocalToeicColors.current
    val shape = ToeicSpaceShapes.medium
    Surface(
        onClick = content.onClick,
        modifier = modifier.hardShadow(shape),
        shape = shape,
        color = colors.card,
        border = BorderStroke(Dimens.strokeThin, colors.line),
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(PictureHeight)) {
                ScenePicture(
                    pictureRes = content.pictureRes,
                    modifier = Modifier.fillMaxSize(),
                )
                IconTile(
                    iconRes = content.iconRes,
                    tone = content.tone,
                    modifier =
                        Modifier
                            .align(
                                Alignment.BottomStart,
                            ).padding(Spacing.smd, Spacing.sm),
                )
            }
            HorizontalDivider(thickness = Dimens.strokeThin, color = colors.line)
            Column(modifier = Modifier.padding(horizontal = Spacing.smd, vertical = Spacing.sm)) {
                Text(
                    text = content.title,
                    style = AppTextStyles.CourseTitle,
                    color = colors.ink,
                )
                Text(
                    text = content.body,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkSoft,
                )
            }
        }
    }
}

/** Tiles in rows of two (three on wide windows); a last row with fewer stretches to fill it. */
@Composable
fun SceneTileGrid(
    tiles: List<SceneTileContent>,
    modifier: Modifier = Modifier,
) {
    val columns =
        when {
            LocalDensity.current.fontScale > ONE_COLUMN_FONT_SCALE -> 1
            currentWindowWidth().isAtLeastMedium -> 3
            else -> 2
        }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        tiles.chunked(columns).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            ) {
                row.forEach { tile ->
                    SceneTile(content = tile, modifier = Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun SceneTileGridPreview() {
    PreviewTheme {
        val listening =
            SceneTileContent(
                title = "Nghe chép",
                body = "Nghe câu rồi gõ lại",
                pictureRes = R.drawable.img_dictation_path,
                iconRes = R.drawable.ic_headphones,
                tone = SkyTone,
                onClick = {},
            )
        val words =
            listening.copy(
                title = "Từ vựng",
                body = "Lật thẻ, tự nhớ",
                pictureRes = R.drawable.img_scene_watchtower,
                iconRes = R.drawable.ic_vocabulary,
                tone = MintTone,
            )
        SceneTileGrid(
            tiles = listOf(listening, words, listening),
            modifier = Modifier.padding(Spacing.md),
        )
    }
}

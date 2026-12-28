package com.toeicspace.android.feature.dictation.presentation.roadmap

import android.app.ActivityManager
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.HaloText
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.StarRow
import com.toeicspace.android.core.ui.components.pageBackground
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.LightToeicColors
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.MapStageColors
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.TaglineCream
import com.toeicspace.android.feature.dictation.domain.DictationLevel
import com.toeicspace.android.feature.dictation.domain.DictationStage
import com.toeicspace.android.feature.dictation.domain.StageState

private val MapMaxWidth = 560.dp
private val NodeWidth = 77.dp
private val NodeHeight = 81.dp
private val CurrentNodeWidth = 92.dp
private val CurrentNodeHeight = 96.dp
private val RingWidth = 102.dp
private val RingHeight = 86.dp
private val RingStroke = 5.dp

/** The number sits on the face of the node, above its thick rim. */
private val NumberLift = 13.dp
private val NumberSize = 25.dp
private val CurrentNumberSize = 30.dp
private val StarsLift = 18.dp
private val PathMascot = 88.dp
private val SignWidth = 224.dp
private val SignHeight = 79.dp
private val SignTextHeight = 54.dp
private val SignTextSize = 15.dp
private val RoadRim = 34.dp
private val RoadWidth = 28.dp

private val RingGold = Color(0xFFFFF1A8)
private val LockedNumber = Color(0xFF4C566B)
private val RoadRimColor = Color(0xFFB9925C)
private val RoadColor = Color(0xFFE7CD98)

/** Dims the daylight paintings for the dark theme. */
private val NightFilter = ColorFilter.tint(Color(0xFFA3A7BD), BlendMode.Modulate)

/** The map is drawn this many half screens beyond the edges, so scrolling never shows a gap. */
private const val HALF_SCREENS_AHEAD = 1
private const val HALF_SCREENS_SHOWN = 3

/**
 * The level as a place to walk through: a road over the painted map with one node per stage. Only
 * the part near the screen is in memory. Phones short of memory, and levels with more stages than
 * their painting has room for, get the same road drawn on squared paper.
 *
 * [locateRequest] scrolls to the learner's stage each time it grows. [topInset] and [bottomInset]
 * are the parts covered by the bars.
 */
@Composable
internal fun StageMap(
    level: DictationLevel,
    locateRequest: Int,
    onStageClick: (DictationStage) -> Unit,
    modifier: Modifier = Modifier,
    bottomInset: Dp = 0.dp,
) {
    val layout =
        remember(level.level, level.stages.size) { StageMapLayout(level.level, level.stages.size) }
    val isPainted = layout.hasPainting && !isLowMemoryPhone()
    BoxWithConstraints(
        modifier = modifier.fillMaxSize().pageBackground(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val width = minOf(maxWidth, MapMaxWidth)
        val unit = width / StageMapLayout.WIDTH
        val unitPx = with(LocalDensity.current) { unit.toPx() }
        val viewport = constraints.maxHeight
        val current = level.stages.indexOfFirst { it.state == StageState.CURRENT }
        val target =
            if (current < 0) {
                0
            } else {
                (layout.stages[current].y * unitPx - viewport / 2).toInt().coerceAtLeast(0)
            }
        val scroll =
            rememberSaveable(level.level, saver = ScrollState.Saver) { ScrollState(target) }
        LaunchedEffect(locateRequest) { if (locateRequest > 0) scroll.animateScrollTo(target) }
        // Changes once per half screen, so scrolling does not recompose on every frame.
        val half = (viewport / 2).coerceAtLeast(1)
        val step by remember(half, scroll) { derivedStateOf { scroll.value / half } }
        val top = (step - HALF_SCREENS_AHEAD) * half / unitPx
        val bottom = (step + HALF_SCREENS_SHOWN + HALF_SCREENS_AHEAD) * half / unitPx

        Box(modifier = Modifier.verticalScroll(scroll).padding(bottom = bottomInset)) {
            Box(modifier = Modifier.width(width).height(unit * layout.height).clipToBounds()) {
                if (isPainted) {
                    // A new level starts with its own slices, never with those of the last one.
                    key(level.level) { MapPainting(level.level, layout, unit, top, bottom) }
                } else {
                    MapRoad(layout)
                }
                MapSign(level = level, unit = unit)
                for (index in layout.stagesIn(top, bottom)) {
                    val point = layout.stages[index]
                    StageNode(
                        stage = level.stages[index],
                        x = unit * point.x,
                        y = unit * point.y,
                        mapWidth = width,
                        onClick = { onStageClick(level.stages[index]) },
                    )
                }
            }
        }
    }
}

@Composable
private fun isLowMemoryPhone(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        context.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true
    }
}

@Composable
private fun BoxScope.MapPainting(
    level: Int,
    layout: StageMapLayout,
    unit: Dp,
    top: Float,
    bottom: Float,
) {
    val filter = if (LocalToeicColors.current.isDark) NightFilter else null
    // The ground shows in this color for the moment a slice takes to load.
    val ground = MapStageColors[(level - 1).mod(MapStageColors.size)]
    Box(modifier = Modifier.matchParentSize().drawBehind { drawRect(ground.copy(alpha = 0.35f)) })
    mapSlices(level).forEachIndexed { index, sliceRes ->
        val sliceTop = index * StageMapLayout.SLICE_HEIGHT
        val sliceHeight = minOf(StageMapLayout.SLICE_HEIGHT, layout.paintingHeight - sliceTop)
        if (sliceTop <= minOf(bottom, layout.height) && sliceTop + sliceHeight >= top) {
            MapSlice(
                sliceRes = sliceRes,
                filter = filter,
                modifier =
                    Modifier
                        .offset(y = unit * sliceTop)
                        .fillMaxWidth()
                        .wrapContentHeight(align = Alignment.Top, unbounded = true)
                        .height(unit * sliceHeight),
            )
        }
    }
}

@Composable
private fun MapSlice(
    @DrawableRes sliceRes: Int,
    filter: ColorFilter?,
    modifier: Modifier,
) {
    if (LocalInspectionMode.current) {
        Image(
            painter = painterResource(sliceRes),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = filter,
            modifier = modifier,
        )
    } else {
        // Decoded away from the main thread: a slice is too big to decode while scrolling.
        AsyncImage(
            model = sliceRes,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = filter,
            modifier = modifier,
        )
    }
}

/** The light map: the road alone, on the squared paper of the page. */
@Composable
private fun BoxScope.MapRoad(layout: StageMapLayout) {
    Box(
        modifier =
            Modifier.matchParentSize().drawBehind {
                val unit = size.width / StageMapLayout.WIDTH
                val road = Path()
                val points = layout.stages
                val start = MapPoint(StageMapLayout.WIDTH / 2, StageMapLayout.SIGN_TOP)
                road.moveTo(start.x * unit, start.y * unit)
                var from = start
                points.forEach { to ->
                    val middle = (from.y + to.y) / 2 * unit
                    road.cubicTo(
                        from.x * unit,
                        middle,
                        to.x * unit,
                        middle,
                        to.x * unit,
                        to.y * unit,
                    )
                    from = to
                }
                drawPath(road, RoadRimColor, style = Stroke(RoadRim.toPx(), cap = StrokeCap.Round))
                drawPath(road, RoadColor, style = Stroke(RoadWidth.toPx(), cap = StrokeCap.Round))
            },
    )
}

/** The name of the place over a wooden sign with the level and its TOEIC scores. */
@Composable
private fun BoxScope.MapSign(
    level: DictationLevel,
    unit: Dp,
) {
    Box(
        modifier =
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = unit * StageMapLayout.SIGN_TOP)
                .size(SignWidth, SignHeight),
    ) {
        Image(
            painter = painterResource(R.drawable.img_map_sign),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier.fillMaxWidth().height(SignTextHeight),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.dictation_label_map_sign, level.level, level.band),
                style = mapTextStyle(SignTextSize),
                color = TaglineCream,
            )
        }
    }
    HaloText(
        text = stringResource(mapPlaceName(level.level)),
        style = AppTextStyles.ScreenTitle.copy(textAlign = TextAlign.Center),
        modifier =
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = unit * StageMapLayout.TITLE_TOP)
                .semantics { heading() },
    )
}

/** Text painted on the map keeps its size: it has to fit its node or its sign. */
@Composable
private fun mapTextStyle(size: Dp): TextStyle {
    val fixed: TextUnit = with(LocalDensity.current) { size.toSp() }
    return AppTextStyles.ScreenTitle.copy(fontSize = fixed, lineHeight = fixed * 1.3f)
}

@Composable
private fun BoxScope.StageNode(
    stage: DictationStage,
    x: Dp,
    y: Dp,
    mapWidth: Dp,
    onClick: () -> Unit,
) {
    val isCurrent = stage.state == StageState.CURRENT
    val width = if (isCurrent) CurrentNodeWidth else NodeWidth
    val height = if (isCurrent) CurrentNodeHeight else NodeHeight
    if (isCurrent) {
        // Oysteic waits on the side of the road with more room.
        val mascotX =
            if (x >
                mapWidth / 2
            ) {
                x - width / 2 - PathMascot
            } else {
                x + width / 2 - StarsLift
            }
        MascotView(
            mascotResId = R.drawable.oy2_surprised,
            size = PathMascot,
            modifier = Modifier.offset(x = mascotX, y = y - height / 2),
        )
        Box(
            modifier =
                Modifier
                    .offset(x = x - RingWidth / 2, y = y - height / 2)
                    .size(RingWidth, RingHeight)
                    .border(RingStroke, RingGold, CircleShape),
        )
    }
    val description = stageDescription(stage)
    Box(
        modifier =
            Modifier
                .offset(x = x - width / 2, y = y - height / 2)
                .size(width, height)
                .clickable(role = Role.Button, onClick = onClick)
                .clearAndSetSemantics {
                    contentDescription = description
                    role = Role.Button
                    onClick {
                        onClick()
                        true
                    }
                },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(stage.state.nodeRes()),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
        )
        Text(
            text = stage.number.toString(),
            style = mapTextStyle(if (isCurrent) CurrentNumberSize else NumberSize),
            color = stage.state.numberColor(),
            modifier = Modifier.padding(bottom = NumberLift),
        )
    }
    if (stage.state == StageState.DONE) {
        StarRow(
            count = stage.stars,
            modifier =
                Modifier
                    .offset(x = x - StarRowWidth / 2, y = y - height / 2 - StarsLift)
                    .clearAndSetSemantics {},
        )
    }
}

private val StarRowWidth = 66.dp

@DrawableRes
internal fun StageState.nodeRes(): Int =
    when (this) {
        StageState.DONE -> R.drawable.img_stage_done
        StageState.CURRENT -> R.drawable.img_stage_current
        StageState.LOCKED -> R.drawable.img_stage_locked
    }

/** The nodes look the same in both themes, and so do the numbers on them. */
internal fun StageState.numberColor(): Color =
    when (this) {
        StageState.DONE -> OnHero
        StageState.CURRENT -> LightToeicColors.ink
        StageState.LOCKED -> LockedNumber
    }

/** "Màn 4, Đang học, 6/28 câu" */
@Composable
internal fun stageDescription(stage: DictationStage): String =
    stringResource(
        R.string.dictation_cd_stage,
        stage.number,
        stringResource(stage.state.labelRes()),
        stage.passedCount,
        stage.itemCount,
    )

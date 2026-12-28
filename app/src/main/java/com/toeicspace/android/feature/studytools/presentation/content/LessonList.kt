package com.toeicspace.android.feature.studytools.presentation.content

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.SegmentedTabs
import com.toeicspace.android.core.ui.components.ToneLabel
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.studytools.domain.StudyGroup
import com.toeicspace.android.feature.studytools.domain.StudyItem
import com.toeicspace.android.feature.studytools.domain.StudyKind
import com.toeicspace.android.feature.studytools.domain.StudyStatus
import com.toeicspace.android.feature.studytools.domain.hasNextLesson
import com.toeicspace.android.feature.studytools.presentation.components.ContentText
import com.toeicspace.android.feature.studytools.presentation.studyLessonName

private const val LOCKED_ALPHA = 0.65f
private val NodeSize = 38.dp
private val RadioSize = 22.dp
private val RadioDotSize = 10.dp
private val LessonRowMinHeight = 62.dp

/** The groups, the filter and the lessons of one kind; the lessons scroll by themselves. */
@Composable
internal fun LessonList(
    state: ContentPickerUiState,
    actions: ContentPickerActions,
    modifier: Modifier = Modifier,
) {
    val kind = state.kind ?: return
    val lessons = state.lessons
    if (lessons != null && lessons.groups.size > 1) {
        GroupChips(
            kind = kind,
            groups = lessons.groups,
            selected = state.group,
            onClick = actions.onGroupClick,
        )
    }
    if (state.canFilter) {
        SegmentedTabs(
            items = LessonFilter.entries,
            selected = state.filter,
            label = {
                stringResource(
                    when (it) {
                        LessonFilter.ALL -> R.string.study_filter_all
                        LessonFilter.NOT_DONE -> R.string.study_filter_not_done
                        LessonFilter.DONE -> R.string.study_filter_done
                    },
                )
            },
            onSelect = actions.onFilterClick,
        )
    }
    if (kind.hasNextLesson) {
        NextLessonRow(
            isSelected = state.selected?.let { it.isNext && it.kind == kind } == true,
            onClick = actions.onNextClick,
        )
    }
    if (state.visibleItems.isNotEmpty() && state.error == null) {
        Lessons(state = state, onItemClick = actions.onItemClick, modifier = modifier)
        return
    }
    // A message can be taller than the room for the list, above all with large text.
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        when {
            state.error != null -> LessonError(state.error, actions)
            state.isLoading -> LoadingState(fullScreen = false)
            else ->
                EmptyState(
                    title = stringResource(R.string.study_title_no_lessons),
                    body = emptyBody(kind, state),
                    fullScreen = false,
                )
        }
    }
}

@Composable
private fun LessonError(
    error: AppError,
    actions: ContentPickerActions,
) {
    // A guest is not someone whose session ran out.
    if (error == AppError.Unauthorized) {
        ErrorState(
            error = error,
            onRetry = null,
            title = stringResource(R.string.study_title_sign_in),
            body = stringResource(R.string.study_body_sign_in),
            onSignInClick = actions.onSignInClick,
            fullScreen = false,
        )
    } else {
        ErrorState(error = error, onRetry = actions.onRetry, fullScreen = false)
    }
}

@Composable
private fun emptyBody(
    kind: StudyKind,
    state: ContentPickerUiState,
): String =
    stringResource(
        when {
            state.filter != LessonFilter.ALL -> R.string.study_body_no_filtered
            kind == StudyKind.COURSE -> R.string.study_body_no_courses
            else -> R.string.study_body_no_lessons
        },
    )

@Composable
private fun GroupChips(
    kind: StudyKind,
    groups: List<StudyGroup>,
    selected: String?,
    onClick: (String) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        groups.forEach { group ->
            val isSelected = group.id == selected
            val shape = MaterialTheme.shapes.small
            Box(
                modifier =
                    Modifier
                        .heightIn(min = Dimens.smallKeySize)
                        .clip(shape)
                        .background(if (isSelected) SkyTone.container else CardSurface)
                        .border(
                            Dimens.strokeThin,
                            if (isSelected) AccentBlue else CardBorder,
                            shape,
                        ).selectable(isSelected, role = Role.Tab) { onClick(group.id) }
                        .padding(horizontal = Spacing.smd, vertical = Spacing.sm),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = groupName(kind, group),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isSelected) SkyTone.content else OceanicInk,
                )
            }
        }
    }
}

@Composable
private fun groupName(
    kind: StudyKind,
    group: StudyGroup,
): String =
    when {
        group.title.isNotBlank() -> group.title
        kind == StudyKind.PART -> stringResource(R.string.exam_label_part, group.order)
        kind == StudyKind.VIDEO -> stringResource(VideoTrackNames[group.order - 1])
        else -> stringResource(R.string.study_label_group, group.order)
    }

private val VideoTrackNames =
    listOf(R.string.video_track_easy, R.string.video_track_medium, R.string.video_track_hard)

@Composable
private fun NextLessonRow(
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.small
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MintTone.container)
                .border(Dimens.strokeThin, CardBorder, shape)
                .selectable(isSelected, role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = Spacing.smd, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_repeat),
            contentDescription = null,
            tint = MintTone.content,
            modifier = Modifier.size(Dimens.iconSm),
        )
        ContentText(
            title = stringResource(R.string.study_label_next),
            body = stringResource(R.string.study_body_next),
            modifier = Modifier.weight(1f),
        )
        RadioMark(isSelected = isSelected)
    }
}

@Composable
private fun Lessons(
    state: ContentPickerUiState,
    onItemClick: (StudyItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = state.visibleItems
    val all = state.lessons?.items.orEmpty()
    // Opens on the chosen lesson, else on the one in progress.
    val start =
        items
            .indexOfFirst { it.content == state.selected }
            .takeIf { it >= 0 }
            ?: items.indexOfFirst { it.status == StudyStatus.DOING }.coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = start)
    LaunchedEffect(state.filter, state.lessons?.selectedGroup) { listState.scrollToItem(start) }
    LazyColumn(state = listState, modifier = modifier.selectableGroup()) {
        itemsIndexed(items, key = { _, item -> item.content.id }) { index, item ->
            LessonRow(
                item = item,
                number = item.content.order.takeIf { it > 0 } ?: (all.indexOf(item) + 1),
                isSelected = item.content == state.selected,
                isFirst = index == 0,
                isLast = index == items.lastIndex,
                onClick = { onItemClick(item) },
            )
        }
    }
}

@Composable
private fun LessonRow(
    item: StudyItem,
    number: Int,
    isSelected: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
) {
    val isLocked = item.status == StudyStatus.LOCKED
    val shape = MaterialTheme.shapes.small
    val selection =
        if (isSelected) {
            Modifier.background(QuietFill, shape).border(Dimens.strokeThin, AccentBlue, shape)
        } else {
            Modifier
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = LessonRowMinHeight)
                .clip(shape)
                .then(selection)
                .selectable(
                    selected = isSelected,
                    enabled = !isLocked,
                    role = Role.RadioButton,
                    onClick = onClick,
                ).pathLine(
                    isDone = item.status == StudyStatus.DONE,
                    isFirst = isFirst,
                    isLast = isLast,
                ).padding(horizontal = Spacing.sm, vertical = Spacing.sm)
                .alpha(if (isLocked) LOCKED_ALPHA else 1f),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LessonNode(status = item.status, number = number)
        ContentText(
            title = studyLessonName(LocalResources.current, item.content),
            body = lessonDetail(item),
            modifier = Modifier.weight(1f),
        )
        item.status?.let { StatusLabel(status = it, isSelected = isSelected) }
        if (isLocked) Box(Modifier.size(RadioSize)) else RadioMark(isSelected = isSelected)
    }
}

/** The path between the nodes: solid after a finished lesson, dashed towards the ones to come. */
@Composable
private fun Modifier.pathLine(
    isDone: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
): Modifier {
    val done = MintTone.content
    val ahead = CardBorder
    return drawBehind {
        val x = Spacing.sm.toPx() + NodeSize.toPx() / 2
        val gap = NodeSize.toPx() / 2
        val dashed = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
        val stroke = Dimens.strokeThin.toPx()
        val color = if (isDone) done else ahead
        val effect = if (isDone) null else dashed
        if (!isFirst) {
            drawLine(color, Offset(x, 0f), Offset(x, center.y - gap), stroke, pathEffect = effect)
        }
        if (!isLast) {
            drawLine(
                color,
                Offset(x, center.y + gap),
                Offset(x, size.height),
                stroke,
                pathEffect = effect,
            )
        }
    }
}

@Composable
private fun LessonNode(
    status: StudyStatus?,
    number: Int,
) {
    val fill =
        when (status) {
            StudyStatus.DONE -> MintTone.container
            StudyStatus.DOING, StudyStatus.LOCKED -> SkyTone.container
            else -> CardSurface
        }
    val color: Color =
        when (status) {
            StudyStatus.DONE -> MintTone.content
            StudyStatus.DOING -> SkyTone.content
            else -> OceanicInk
        }
    val icon =
        when (status) {
            StudyStatus.DONE -> R.drawable.ic_check
            StudyStatus.DOING -> R.drawable.ic_play
            StudyStatus.LOCKED -> R.drawable.ic_lock
            else -> null
        }
    Box(
        modifier =
            Modifier
                .size(NodeSize)
                .background(fill, CircleShape)
                .border(Dimens.strokeThin, color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(Spacing.md),
            )
        } else {
            Text(
                text = "$number",
                style = MaterialTheme.typography.labelLarge,
                color = color,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StatusLabel(
    status: StudyStatus,
    isSelected: Boolean,
) {
    val isAgain = status == StudyStatus.DONE && isSelected
    ToneLabel(
        text =
            stringResource(
                when (status) {
                    StudyStatus.TODO -> R.string.study_status_todo
                    StudyStatus.DOING -> R.string.study_status_doing
                    StudyStatus.DONE ->
                        if (isAgain) R.string.study_status_again else R.string.study_status_done
                    StudyStatus.LOCKED -> R.string.study_status_locked
                },
            ),
        tone =
            when {
                isAgain -> LilacTone
                status == StudyStatus.DONE -> MintTone
                else -> SkyTone
            },
    )
}

@Composable
private fun RadioMark(isSelected: Boolean) {
    Box(
        modifier =
            Modifier
                .size(RadioSize)
                .background(if (isSelected) AccentBlue else CardSurface, CircleShape)
                .border(Dimens.strokeThin, if (isSelected) AccentBlue else CardBorder, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Box(Modifier.size(RadioDotSize).background(CardSurface, CircleShape))
        }
    }
}

/** The quiet line under a lesson: what is done of it, or how long it is. */
@Composable
private fun lessonDetail(item: StudyItem): String? {
    val content = item.content
    val isStarted = item.done > 0
    return when {
        content.isDueWords -> stringResource(R.string.study_detail_due, item.total)
        item.status == StudyStatus.LOCKED ->
            stringResource(R.string.study_detail_locked, content.order - 1)
        item.stars > 0 -> stringResource(R.string.study_detail_stars, item.stars)
        else ->
            when (content.kind) {
                StudyKind.DICTATION ->
                    if (isStarted) {
                        stringResource(R.string.study_detail_sentences_of, item.done, item.total)
                    } else {
                        stringResource(R.string.study_detail_sentences, item.total)
                    }
                StudyKind.PART ->
                    if (isStarted) {
                        stringResource(R.string.study_detail_questions_of, item.done, item.total)
                    } else {
                        stringResource(R.string.study_detail_questions, item.total)
                    }
                StudyKind.VOCABULARY ->
                    if (isStarted) {
                        stringResource(R.string.study_detail_words_of, item.done, item.total)
                    } else {
                        stringResource(R.string.study_detail_words, item.total)
                    }
                StudyKind.GRAMMAR ->
                    stringResource(R.string.study_detail_parts_of, item.done, item.total)
                StudyKind.EXAM ->
                    stringResource(R.string.study_detail_exam, item.total, item.minutes)
                StudyKind.NEWS, StudyKind.VIDEO ->
                    item.minutes
                        .takeIf { it > 0 }
                        ?.let { stringResource(R.string.study_value_minutes, it) }
                StudyKind.COURSE -> item.note
            }
    }
}

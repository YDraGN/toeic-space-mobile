package com.toeicspace.android.feature.classes.presentation.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.IconTile
import com.toeicspace.android.core.ui.components.SceneAppBar
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.components.pageBackground
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.classes.domain.StudentClass
import com.toeicspace.android.feature.classes.domain.StudentClassStatus
import java.time.Instant
import java.time.LocalDate

private val InfoIconSize = 16.dp
private val CardTileSize = 46.dp

/** Back and the screen title, like the course page. */
@Composable
internal fun ClassesTopBar(
    title: String,
    onBackClick: () -> Unit,
    compact: Boolean = false,
) {
    SceneAppBar(
        title = title,
        onBackClick = onBackClick,
        scene = ToeicScene.VILLAGE,
        compact = compact,
    )
}

/** The status of a class as a pill in its own tone. */
@Composable
internal fun ClassStatusTag(
    status: StudentClassStatus,
    modifier: Modifier = Modifier,
) {
    val tone = status.tone
    Text(
        text = stringResource(status.labelRes),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = tone.content,
        maxLines = 2,
        modifier =
            modifier
                .clip(PillShape)
                .background(tone.container)
                .padding(horizontal = Spacing.sm, vertical = Spacing.space2),
    )
}

/** Why a paused, completed or archived class is limited; draws nothing for the other statuses. */
@Composable
internal fun ClassStatusNote(
    status: StudentClassStatus,
    modifier: Modifier = Modifier,
) {
    val noteRes = status.noteRes ?: return
    val tone = status.tone
    val isPaused = status == StudentClassStatus.PAUSED
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(tone.container, MaterialTheme.shapes.small)
                .padding(horizontal = Spacing.smd, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(if (isPaused) R.drawable.ic_pause else R.drawable.ic_lock),
            contentDescription = null,
            tint = tone.content,
            modifier = Modifier.size(InfoIconSize),
        )
        Text(text = stringResource(noteRes), style = AppTextStyles.Caption, color = tone.content)
    }
}

/** A small icon and one line of text: the teacher or the dates on a class card. */
@Composable
internal fun ClassInfoLine(
    @DrawableRes iconRes: Int,
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(InfoIconSize),
        )
        Text(
            text = text,
            style = AppTextStyles.Caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The sign-in screens' background picture behind both class screens. */
@Composable
internal fun ClassesPageBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier.fillMaxSize().pageBackground()) {
        content()
    }
}

/** One class in a list: its tile, name, teacher, dates with the status, and the next session. */
@Composable
internal fun ClassCard(
    studentClass: StudentClass,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    nextSessionAt: Instant? = null,
) {
    val colors = LocalToeicColors.current
    ToeicCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(Spacing.smd),
        onClick = onClick,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(
                iconRes = R.drawable.ic_graduation_cap,
                tone = classTone(studentClass.id),
                size = CardTileSize,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = studentClass.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = studentClass.teacherText(),
                    style = AppTextStyles.Caption,
                    color = colors.inkSoft,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.padding(top = Spacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = studentClass.dateRangeText(),
                        style = AppTextStyles.Caption,
                        color = colors.inkSoft,
                        modifier = Modifier.weight(1f),
                    )
                    studentClass.status?.let { ClassStatusTag(status = it) }
                }
                nextSessionAt?.let {
                    ClassInfoLine(
                        iconRes = R.drawable.ic_clock,
                        text =
                            stringResource(
                                R.string.my_classes_label_next_session,
                                it.sessionTimeText(),
                                it.sessionShortDayText(),
                            ),
                        modifier = Modifier.padding(top = Spacing.xs),
                    )
                }
            }
        }
    }
}

/** Neighbouring classes get different tiles; a class always keeps its own. */
@Composable
@ReadOnlyComposable
private fun classTone(classId: String): TagTone {
    val tones = listOf(SkyTone, LilacTone, PeachTone, MintTone)
    return tones[Math.floorMod(classId.hashCode(), tones.size)]
}

internal val PreviewClasses =
    listOf(
        StudentClass(
            id = "c1",
            code = "TOEIC-650-K12",
            name = "Luyện thi TOEIC 650+ buổi tối",
            description =
                "Lớp tập trung Part 3, 4 và Part 7, mỗi tuần một bài thi thử có chữa chi tiết. " +
                    "Giáo viên theo sát tiến độ từng bạn qua bài tập về nhà.",
            status = StudentClassStatus.ACTIVE,
            startDate = LocalDate.of(2026, 9, 7),
            endDate = LocalDate.of(2026, 12, 20),
            teacherName = "Trần Thu Hà",
            hasTeacher = true,
        ),
        StudentClass(
            id = "c2",
            code = "SW-K03",
            name = "TOEIC Speaking & Writing cơ bản",
            description = null,
            status = StudentClassStatus.DRAFT,
            startDate = LocalDate.of(2027, 1, 4),
            endDate = null,
            teacherName = null,
            hasTeacher = false,
        ),
        StudentClass(
            id = "c3",
            code = "LR-450-K08",
            name = "Nền tảng TOEIC 450",
            description = null,
            status = StudentClassStatus.COMPLETED,
            startDate = LocalDate.of(2026, 3, 2),
            endDate = LocalDate.of(2026, 6, 28),
            teacherName = "Lê Minh Quân",
            hasTeacher = true,
        ),
        StudentClass(
            id = "c4",
            code = "LR-300-K01",
            name = "Làm quen TOEIC",
            description = null,
            status = StudentClassStatus.ARCHIVED,
            startDate = LocalDate.of(2025, 10, 6),
            endDate = LocalDate.of(2026, 1, 18),
            teacherName = null,
            hasTeacher = true,
        ),
        StudentClass(
            id = "c5",
            code = "LR-550-K10",
            name = "Luyện đề TOEIC 550",
            description = null,
            status = StudentClassStatus.PAUSED,
            startDate = LocalDate.of(2026, 10, 5),
            endDate = LocalDate.of(2027, 2, 7),
            teacherName = "Phạm Gia Bảo",
            hasTeacher = true,
        ),
    )

@Preview(showBackground = true, backgroundColor = 0xFFE7FAFF, widthDp = 390)
@Composable
private fun ClassCardPreview() {
    ToeicSpaceTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            PreviewClasses.forEach { ClassCard(studentClass = it, onClick = {}) }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFE7FAFF, widthDp = 390)
@Composable
private fun ClassStatusTagPreview() {
    ToeicSpaceTheme {
        Row(
            modifier = Modifier.padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            StudentClassStatus.entries.forEach { ClassStatusTag(status = it) }
        }
    }
}

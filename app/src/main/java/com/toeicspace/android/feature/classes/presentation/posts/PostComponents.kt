package com.toeicspace.android.feature.classes.presentation.posts

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.feature.classes.domain.ClassPost
import com.toeicspace.android.feature.classes.domain.PostType
import com.toeicspace.android.feature.classes.presentation.assignment.momentText
import com.toeicspace.android.feature.classes.presentation.components.TonePill
import java.time.Instant

private val AvatarSize = 40.dp
private val AvatarIconSize = 20.dp
private val MinTouchHeight = 48.dp

/** A photo, or [iconRes] until it loads and when there is none. The name beside it says who it is. */
@Composable
internal fun PostAvatar(
    imageUrl: String?,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int = R.drawable.ic_account,
    tone: TagTone = SkyTone,
) {
    Box(
        modifier =
            modifier
                .size(AvatarSize)
                .clip(CircleShape)
                .background(tone.container)
                .border(Dimens.strokeThin, CardBorder, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tone.content,
            modifier = Modifier.size(AvatarIconSize),
        )
        if (imageUrl != null) {
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Who wrote it and when. */
@Composable
internal fun AuthorLines(
    name: String?,
    createdAt: Instant,
    isEdited: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = name ?: stringResource(R.string.post_label_unknown_author),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        val time = createdAt.momentText()
        Text(
            text = if (isEdited) stringResource(R.string.post_label_edited, time) else time,
            style = AppTextStyles.Caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** An automatic post has no author: its kind stands in for the name. */
@Composable
internal fun PostHeader(
    post: ClassPost,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (post.isManual) {
            PostAvatar(imageUrl = post.avatarUrl)
        } else {
            PostAvatar(imageUrl = null, iconRes = post.type.iconRes, tone = post.type.tone)
        }
        AuthorLines(
            name = if (post.isManual) post.authorName else stringResource(post.type.labelRes),
            createdAt = post.createdAt,
            isEdited = post.isManual && post.isEdited,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

/** The kind of a post written by a person, and whether it is pinned. */
@Composable
internal fun PostTags(post: ClassPost) {
    if (!post.isManual && !post.isPinned) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (post.isManual) {
            TonePill(text = stringResource(post.type.labelRes), tone = post.type.tone)
        }
        if (post.isPinned) {
            Icon(
                painter = painterResource(R.drawable.ic_pin),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(Dimens.iconSm),
            )
            Text(
                text = stringResource(R.string.post_label_pinned),
                style = AppTextStyles.Caption,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
internal fun PostTitle(post: ClassPost) {
    post.title?.let {
        Text(
            text = it,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** The deadline and the way to the assignment a post announces. */
@Composable
internal fun AssignmentLink(
    post: ClassPost,
    onAssignmentClick: (assignmentId: String) -> Unit,
) {
    if (post.type != PostType.ASSIGNMENT) return
    Text(
        text =
            post.dueAt?.let { stringResource(R.string.post_label_due, it.momentText()) }
                ?: stringResource(R.string.assignment_value_no_due),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    post.assignmentId?.let { id ->
        TextButton(onClick = { onAssignmentClick(id) }) {
            Text(stringResource(R.string.post_action_open_assignment))
        }
    }
}

/** The way from a post about a new material to the materials of the class. */
@Composable
internal fun MaterialsLink(
    post: ClassPost,
    onMaterialsClick: () -> Unit,
) {
    if (post.type != PostType.MATERIAL) return
    TextButton(onClick = onMaterialsClick) {
        Text(stringResource(R.string.post_action_open_materials))
    }
}

@Composable
internal fun HeartButton(
    post: ClassPost,
    onClick: () -> Unit,
) = HeartButton(isHearted = post.isHearted, count = post.heartCount, onClick = onClick)

/** Also used for comments elsewhere; a guest sees the count but cannot tap. */
@Composable
internal fun HeartButton(
    isHearted: Boolean,
    count: Int,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val description = stringResource(R.string.post_cd_heart, count)
    CountRow(
        iconRes = if (isHearted) R.drawable.ic_heart_filled else R.drawable.ic_heart,
        count = count,
        color =
            if (isHearted) {
                BlushTone.content
            } else {
                AccentBlue
            },
        modifier =
            Modifier
                .clip(PillShape)
                .toggleable(
                    value = isHearted,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = { onClick() },
                ).semantics { contentDescription = description },
    )
}

@Composable
internal fun ReplyCount(
    count: Int,
    onClick: () -> Unit,
) {
    val description = stringResource(R.string.post_cd_replies, count)
    CountRow(
        iconRes = R.drawable.ic_message,
        count = count,
        color = AccentBlue,
        modifier =
            Modifier
                .clip(PillShape)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = description },
    )
}

@Composable
private fun CountRow(
    @DrawableRes iconRes: Int,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.heightIn(min = MinTouchHeight).padding(horizontal = Spacing.smd),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painter = painterResource(iconRes), contentDescription = null, tint = color)
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = color,
            // Already part of the description of the whole button.
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}

@Composable
internal fun ConfirmDialog(
    title: String,
    body: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    enabled: Boolean = true,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text = body, style = AppTextStyles.ReadingBody) },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = enabled) {
                Text(text = confirmText, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = enabled) { Text(dismissText) }
        },
    )
}

internal fun previewPost(
    id: String,
    type: PostType = PostType.DISCUSSION,
    title: String? = null,
    content: String = "Có bạn nào ghi lại **Part 3** hôm nay không?",
) = ClassPost(
    id = id,
    classId = "c1",
    type = type,
    authorId = "u1",
    authorName = "Minh Anh",
    avatarUrl = null,
    title = title,
    content = content,
    createdAt = Instant.parse("2026-12-24T03:00:00Z"),
    isEdited = false,
    isPinned = type == PostType.ANNOUNCEMENT,
    allowReplies = true,
    replyCount = 2,
    heartCount = 5,
    isHearted = type == PostType.DISCUSSION,
    attachments = emptyList(),
    assignmentId = "a1".takeIf { type == PostType.ASSIGNMENT },
    dueAt = null,
)

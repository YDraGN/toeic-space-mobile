package com.toeicspace.android.feature.main.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.BrandLogo
import com.toeicspace.android.core.ui.components.PillButton
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.SceneTitle
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.SmallKeyLip
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.components.ToeicScenePage
import com.toeicspace.android.core.ui.components.UserAvatar
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.hardShadow

/** Content stays readable on wide screens; past this it is centered on the sheet. */
private val ContentMaxWidth = 840.dp
private val LogoTileHeight = 48.dp
private val LogoTileShape = RoundedCornerShape(15.dp)
private val LogoHeight = 34.dp
private val HeaderAvatarSize = 62.dp

/** What the header of every tab needs: who is there, and where its keys lead. */
data class MainTabChrome(
    val viewer: Viewer,
    val timeOfDay: TimeOfDay = TimeOfDay.MORNING,
    /** The lighthouse at this hour, behind the header of the home tab. */
    val homeScene: ToeicScene = ToeicScene.LIGHTHOUSE_MORNING,
    val unreadCount: Int = 0,
    val onNotificationsClick: () -> Unit = {},
    val onSignInClick: () -> Unit = {},
    val onSignUpClick: () -> Unit = {},
    val onAvatarClick: () -> Unit = {},
)

/**
 * The page of one tab: logo and keys on the tab's [scene], its [title] with a short [note], and the
 * content on the sheet below. [showAvatar] puts the member's avatar beside the title. Content that
 * lays itself out on wide windows sets [fillWidth].
 */
@Composable
internal fun MainTabPage(
    chrome: MainTabChrome,
    scene: ToeicScene,
    title: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    showAvatar: Boolean = false,
    fillWidth: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    ToeicScenePage(
        scene = scene,
        modifier = modifier,
        header = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                LogoTile()
                HeaderKeys(chrome = chrome)
            }
            Row(
                modifier = Modifier.padding(horizontal = Spacing.xs),
                horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val member = chrome.viewer as? Viewer.Member
                if (showAvatar && member != null) {
                    UserAvatar(
                        onClick = chrome.onAvatarClick,
                        imageUrl = member.avatarUrl,
                        size = HeaderAvatarSize,
                    )
                }
                SceneTitle(title = title, note = note, modifier = Modifier.weight(1f))
            }
        },
    ) {
        Box(
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .then(if (fillWidth) Modifier else Modifier.widthIn(max = ContentMaxWidth))
                    .fillMaxWidth()
                    .fillMaxHeight(),
            content = content,
        )
    }
}

@Composable
private fun LogoTile() {
    val colors = LocalToeicColors.current
    Box(
        modifier =
            Modifier
                .height(LogoTileHeight)
                .hardShadow(
                    shape = LogoTileShape,
                    offsetX = 0.dp,
                    offsetY = SmallKeyLip,
                    color = colors.buttonShadow,
                ).background(colors.card, LogoTileShape)
                .border(Dimens.strokeThin, colors.line, LogoTileShape)
                .padding(horizontal = Spacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        BrandLogo(height = LogoHeight)
    }
}

/** The bell for a member; a guest gets "Đăng nhập" instead. */
@Composable
private fun HeaderKeys(chrome: MainTabChrome) {
    when (chrome.viewer) {
        Viewer.Guest ->
            PillButton(
                text = stringResource(id = R.string.auth_action_go_to_sign_in),
                onClick = chrome.onSignInClick,
            )
        is Viewer.Member -> {
            val unread = chrome.unreadCount
            ToeicIconButton(
                onClick = chrome.onNotificationsClick,
                badgeCount = unread.takeIf { it > 0 },
                contentDescription =
                    if (unread > 0) {
                        stringResource(R.string.notification_cd_bell_unread, unread)
                    } else {
                        stringResource(R.string.common_cd_notifications)
                    },
            ) {
                Icon(painter = painterResource(id = R.drawable.ic_bell), contentDescription = null)
            }
        }
    }
}

@get:StringRes
internal val TimeOfDay.noteRes: Int
    get() =
        when (this) {
            TimeOfDay.MORNING -> R.string.main_note_morning
            TimeOfDay.AFTERNOON -> R.string.main_note_afternoon
            TimeOfDay.EVENING -> R.string.main_note_evening
        }

internal val PreviewMember = Viewer.Member(fullName = "Nguyễn Minh Anh", email = "a@example.com")

@ScreenPreviews
@Composable
private fun MainTabPageMemberPreview() {
    PreviewTheme {
        MainTabPage(
            chrome = MainTabChrome(viewer = PreviewMember, unreadCount = 3),
            scene = ToeicScene.LIGHTHOUSE_MORNING,
            title = "Chào Minh Anh",
            note = "Buổi sáng an lành",
            showAvatar = true,
        ) {}
    }
}

@ScreenPreviews
@Composable
private fun MainTabPageGuestPreview() {
    PreviewTheme {
        MainTabPage(
            chrome = MainTabChrome(viewer = Viewer.Guest),
            scene = ToeicScene.VILLAGE,
            title = "Lớp học",
            note = "Dành cho học viên",
        ) {}
    }
}

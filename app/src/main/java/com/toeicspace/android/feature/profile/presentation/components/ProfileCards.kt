package com.toeicspace.android.feature.profile.presentation.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.model.ThemePreference
import com.toeicspace.android.core.ui.components.EditableAvatar
import com.toeicspace.android.core.ui.components.HeroButton
import com.toeicspace.android.core.ui.components.HeroCard
import com.toeicspace.android.core.ui.components.HeroOutlineButton
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SegmentedTabs
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToneLabel
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.HeroInks
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SunlitOnHero
import com.toeicspace.android.feature.profile.domain.UserProfile
import com.toeicspace.android.feature.profile.presentation.ProfileStats
import com.toeicspace.android.feature.profile.presentation.labelRes

private val AvatarSize = 78.dp
private val StatIconSize = 32.dp
private val StatGlyphSize = 18.dp
private const val STAT_ICON_ALPHA = 0.25f

/** The member's own card: photo, name, goal, a few words about themselves and their numbers. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MemberCard(
    fullName: String,
    email: String,
    profile: UserProfile?,
    stats: ProfileStats,
    isUploadingAvatar: Boolean,
    onAvatarPicked: (String) -> Unit,
    onEditClick: () -> Unit,
) {
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EditableAvatar(
                onPhotoPicked = { uri -> if (uri != null) onAvatarPicked(uri.toString()) },
                imageUrl = profile?.avatarUrl,
                isUploading = isUploadingAvatar,
                size = AvatarSize,
            )
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    text = fullName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = OceanicInk,
                )
                Text(text = email, style = AppTextStyles.Caption, color = InkSoft)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    profile?.currentLevel?.let {
                        ToneLabel(text = stringResource(it.labelRes), tone = LilacTone)
                    }
                    profile?.targetScore?.let {
                        ToneLabel(
                            text = stringResource(R.string.profile_label_goal, it),
                            tone = MintTone,
                        )
                    }
                }
            }
        }
        profile?.biography?.takeIf { it.isNotBlank() }?.let {
            Text(text = it, style = MaterialTheme.typography.bodyMedium, color = InkSoft)
        }
        StatRow(stats)
        SecondaryButton(
            text = stringResource(R.string.profile_action_edit),
            onClick = onEditClick,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = {
                Icon(painter = painterResource(R.drawable.ic_pencil), contentDescription = null)
            },
        )
    }
}

@Composable
private fun StatRow(stats: ProfileStats) {
    if (stats == ProfileStats()) return
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        stats.reviewStreak?.let {
            StatCard(it, R.string.profile_label_streak, R.drawable.ic_calendar, HeroBrushes.Blue)
        }
        stats.stagesPassed?.let {
            StatCard(it, R.string.profile_label_stages, R.drawable.ic_map, HeroBrushes.Green)
        }
        stats.wordsLearned?.let {
            StatCard(it, R.string.profile_label_words, R.drawable.ic_notepad, HeroBrushes.Purple)
        }
    }
}

@Composable
private fun RowScope.StatCard(
    value: Int,
    @StringRes labelRes: Int,
    @DrawableRes iconRes: Int,
    brush: Brush,
) {
    HeroCard(
        brush = brush,
        contentPadding = PaddingValues(horizontal = Spacing.xs, vertical = Spacing.sm),
        modifier = Modifier.weight(1f).fillMaxHeight().semantics(mergeDescendants = true) {},
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(StatIconSize)
                        .background(OnHero.copy(alpha = STAT_ICON_ALPHA), CircleShape)
                        .border(Dimens.strokeSoft, OnHero, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = SunlitOnHero,
                    modifier = Modifier.size(StatGlyphSize),
                )
            }
            Text(text = value.toString(), style = MaterialTheme.typography.headlineMedium)
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Guests have no account yet, so the first card invites them to make one. */
@Composable
internal fun GuestCard(
    onSignUpClick: () -> Unit,
    onSignInClick: () -> Unit,
) {
    HeroCard(brush = HeroBrushes.Blue, modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = stringResource(R.string.profile_title_guest),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = stringResource(R.string.profile_body_guest),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            MascotView(mascotResId = R.drawable.oy2_hello, size = Dimens.mascotSm)
        }
        HeroButton(
            text = stringResource(R.string.profile_action_create_account),
            onClick = onSignUpClick,
            contentColor = HeroInks.Blue,
            modifier = Modifier.fillMaxWidth(),
        )
        HeroOutlineButton(
            text = stringResource(R.string.onboarding_action_sign_in),
            onClick = onSignInClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Light, dark or like the device. */
@Composable
internal fun ThemeCard(
    theme: ThemePreference,
    onThemeChange: (ThemePreference) -> Unit,
) {
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.profile_section_theme),
            style = MaterialTheme.typography.titleLarge,
            color = OceanicInk,
        )
        SegmentedTabs(
            items = ThemePreference.entries,
            selected = theme,
            label = { stringResource(it.labelRes()) },
            onSelect = onThemeChange,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@StringRes
private fun ThemePreference.labelRes(): Int =
    when (this) {
        ThemePreference.LIGHT -> R.string.theme_label_light
        ThemePreference.DARK -> R.string.theme_label_dark
        ThemePreference.SYSTEM -> R.string.theme_label_system
    }

@ScreenPreviews
@Composable
private fun ProfileCardsPreview() {
    PreviewTheme {
        Column(
            modifier = Modifier.padding(Spacing.md).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            MemberCard(
                fullName = "Nguyễn Minh Anh",
                email = "minhanh@example.com",
                profile = null,
                stats = ProfileStats(reviewStreak = 4, stagesPassed = 3, wordsLearned = 126),
                isUploadingAvatar = false,
                onAvatarPicked = {},
                onEditClick = {},
            )
            GuestCard(onSignUpClick = {}, onSignInClick = {})
            ThemeCard(theme = ThemePreference.LIGHT, onThemeChange = {})
        }
    }
}

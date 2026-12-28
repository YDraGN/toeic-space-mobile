package com.toeicspace.android.feature.profile.presentation

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.BuildConfig
import com.toeicspace.android.R
import com.toeicspace.android.core.model.ThemePreference
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.WebPages
import com.toeicspace.android.core.ui.components.AskSheet
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicListDivider
import com.toeicspace.android.core.ui.components.ToeicListRow
import com.toeicspace.android.core.ui.components.ToeicListSection
import com.toeicspace.android.core.ui.components.ToeicSnackbarTone
import com.toeicspace.android.core.ui.components.showSnackbar
import com.toeicspace.android.core.ui.openInCustomTab
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.main.presentation.Viewer
import com.toeicspace.android.feature.notification.presentation.rememberNotificationToggle
import com.toeicspace.android.feature.profile.domain.EnglishLevel
import com.toeicspace.android.feature.profile.domain.UserProfile
import com.toeicspace.android.feature.profile.presentation.avatar.AvatarCropRoute
import com.toeicspace.android.feature.profile.presentation.avatar.AvatarCropViewModel
import com.toeicspace.android.feature.profile.presentation.components.GuestCard
import com.toeicspace.android.feature.profile.presentation.components.MemberCard
import com.toeicspace.android.feature.profile.presentation.components.ThemeCard
import kotlinx.coroutines.launch

private val ButtonIconSize = 20.dp

/**
 * The learner's own space, and for now also the settings: account, app and support links, sign out.
 * When settings grow (theme, language) they move back to a screen of their own.
 */
@Composable
internal fun ProfileTab(
    viewer: Viewer,
    onSignUpClick: () -> Unit,
    onSignInClick: () -> Unit,
    onAccountInfoClick: () -> Unit,
    onChangePasswordClick: () -> Unit,
    onSignOutClick: () -> Unit,
    snackbarHostState: SnackbarHostState,
    onMyCoursesClick: () -> Unit = {},
    onMyClassesClick: () -> Unit = {},
    onTeacherApplicationClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
    statsViewModel: ProfileStatsViewModel = hiltViewModel(),
    cropViewModel: AvatarCropViewModel = hiltViewModel(),
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val isUploadingAvatar by viewModel.isUploadingAvatar.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    val theme by viewModel.theme.collectAsStateWithLifecycle()
    val tokenToCopy by viewModel.tokenToCopy.collectAsStateWithLifecycle()
    val stats by statsViewModel.stats.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewer) {
        if (viewer is Viewer.Member) statsViewModel.onResume()
        onPauseOrDispose { }
    }
    val notifications = rememberNotificationToggle()
    val context = LocalContext.current

    val scope = rememberCoroutineScope()
    val toolbarColor = MaterialTheme.colorScheme.background
    val noBrowserText = stringResource(id = R.string.common_msg_no_browser)
    val openWebPage: (String) -> Unit = { url ->
        if (!context.openInCustomTab(url, toolbarColor)) {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(noBrowserText, ToeicSnackbarTone.ERROR)
            }
        }
    }

    val messageText = message?.let { stringResource(id = it.messageRes()) }
    LaunchedEffect(message) {
        if (messageText != null) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(messageText)
            viewModel.onMessageShown()
        }
    }
    val tokenLabel = stringResource(id = R.string.dev_label_push_token)
    LaunchedEffect(tokenToCopy) {
        val token = tokenToCopy ?: return@LaunchedEffect
        context
            .getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText(tokenLabel, token))
        viewModel.onPushTokenCopied()
    }

    AvatarCropRoute(viewModel = cropViewModel, onCropped = viewModel::onAvatarCropped)
    ProfileContent(
        viewer = viewer,
        profile = profile,
        versionName = BuildConfig.VERSION_NAME,
        onSignUpClick = onSignUpClick,
        onSignInClick = onSignInClick,
        onAccountInfoClick = onAccountInfoClick,
        onChangePasswordClick = onChangePasswordClick,
        onSignOutClick = onSignOutClick,
        onTermsClick = { openWebPage(WebPages.TERMS) },
        onPrivacyClick = { openWebPage(WebPages.PRIVACY) },
        modifier = modifier,
        isUploadingAvatar = isUploadingAvatar,
        onAvatarPicked = cropViewModel::onPhotoPicked,
        onMyCoursesClick = onMyCoursesClick,
        onMyClassesClick = onMyClassesClick,
        onTeacherApplicationClick = onTeacherApplicationClick,
        notificationsEnabled = notifications.enabled,
        onNotificationsToggle = notifications.onToggle,
        stats = stats,
        theme = theme,
        onThemeChange = viewModel::onThemeChange,
        devTools =
            if (BuildConfig.DEBUG) {
                DevTools(
                    onTestCrash = viewModel::onTestCrash,
                    onTestNonFatal = viewModel::onTestNonFatal,
                    onCopyPushToken = viewModel::onCopyPushToken,
                )
            } else {
                null
            },
    )
}

/** Debug builds only (PBL-110): try Crashlytics and FCM without waiting for a real crash. */
internal data class DevTools(
    val onTestCrash: () -> Unit,
    val onTestNonFatal: () -> Unit,
    val onCopyPushToken: () -> Unit,
)

@Composable
internal fun ProfileContent(
    viewer: Viewer,
    profile: UserProfile?,
    versionName: String,
    onSignUpClick: () -> Unit,
    onSignInClick: () -> Unit,
    onAccountInfoClick: () -> Unit,
    onChangePasswordClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onTermsClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    modifier: Modifier = Modifier,
    isUploadingAvatar: Boolean = false,
    onAvatarPicked: (String) -> Unit = {},
    onMyCoursesClick: () -> Unit = {},
    onMyClassesClick: () -> Unit = {},
    onTeacherApplicationClick: () -> Unit = {},
    notificationsEnabled: Boolean = false,
    onNotificationsToggle: (Boolean) -> Unit = {},
    stats: ProfileStats = ProfileStats(),
    theme: ThemePreference = ThemePreference.LIGHT,
    onThemeChange: (ThemePreference) -> Unit = {},
    devTools: DevTools? = null,
) {
    var asksSignOut by rememberSaveable { mutableStateOf(false) }
    if (asksSignOut) {
        AskSheet(
            title = stringResource(R.string.profile_dialog_sign_out_title),
            body = stringResource(R.string.profile_dialog_sign_out_body),
            confirmText = stringResource(R.string.profile_action_sign_out),
            dismissText = stringResource(R.string.profile_action_stay),
            mascotResId = R.drawable.oy2_waiting,
            isDestructive = true,
            onConfirm = {
                asksSignOut = false
                onSignOutClick()
            },
            onDismiss = { asksSignOut = false },
        )
    }
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.md)
                .padding(top = Spacing.sm, bottom = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        when (viewer) {
            Viewer.Guest -> GuestCard(onSignUpClick = onSignUpClick, onSignInClick = onSignInClick)
            is Viewer.Member -> {
                MemberCard(
                    fullName = viewer.fullName,
                    email = viewer.email,
                    profile = profile,
                    stats = stats,
                    isUploadingAvatar = isUploadingAvatar,
                    onAvatarPicked = onAvatarPicked,
                    onEditClick = onAccountInfoClick,
                )
                ToeicListSection(
                    title = stringResource(id = R.string.my_courses_section_learning),
                ) {
                    ToeicListRow(
                        iconRes = R.drawable.ic_graduation_cap,
                        label = stringResource(id = R.string.my_courses_title),
                        supportingText = stringResource(id = R.string.my_courses_body_entry),
                        onClick = onMyCoursesClick,
                        modifier = Modifier.testTag(TestTags.MY_COURSES_ENTRY),
                    )
                    ToeicListDivider()
                    ToeicListRow(
                        iconRes = R.drawable.ic_users,
                        label = stringResource(id = R.string.my_classes_title),
                        supportingText = stringResource(id = R.string.my_classes_body_entry),
                        onClick = onMyClassesClick,
                    )
                }
                ToeicListSection(title = stringResource(id = R.string.profile_section_account)) {
                    ToeicListRow(
                        iconRes = R.drawable.ic_account,
                        label = stringResource(id = R.string.profile_action_account_info),
                        onClick = onAccountInfoClick,
                    )
                    ToeicListDivider()
                    ToeicListRow(
                        iconRes = R.drawable.ic_key,
                        label = stringResource(id = R.string.profile_action_change_password),
                        iconBackground = PeachTone.container,
                        onClick = onChangePasswordClick,
                    )
                    // Teachers and admins have nothing to apply for.
                    if (viewer.role == UserRole.User) {
                        ToeicListDivider()
                        ToeicListRow(
                            iconRes = R.drawable.ic_graduation_cap,
                            label = stringResource(id = R.string.teacher_application_title),
                            supportingText =
                                stringResource(id = R.string.teacher_application_body_entry),
                            onClick = onTeacherApplicationClick,
                            modifier = Modifier.testTag(TestTags.TEACHER_APPLICATION_ENTRY),
                        )
                    }
                }
            }
        }

        ThemeCard(theme = theme, onThemeChange = onThemeChange)

        ToeicListSection(title = stringResource(id = R.string.profile_section_app)) {
            ToeicListRow(
                iconRes = R.drawable.ic_bell,
                label = stringResource(id = R.string.profile_label_notifications),
                supportingText = stringResource(id = R.string.profile_body_notifications),
                iconBackground = BlushTone.container,
                trailing = {
                    Switch(checked = notificationsEnabled, onCheckedChange = onNotificationsToggle)
                },
            )
        }

        if (devTools != null) DevToolsSection(devTools)

        ToeicListSection(title = stringResource(id = R.string.profile_section_support)) {
            ToeicListRow(
                iconRes = R.drawable.ic_file_text,
                label = stringResource(id = R.string.profile_label_terms),
                onClick = onTermsClick,
            )
            ToeicListDivider()
            ToeicListRow(
                iconRes = R.drawable.ic_shield,
                label = stringResource(id = R.string.profile_label_privacy),
                iconBackground = PeachTone.container,
                onClick = onPrivacyClick,
            )
            ToeicListDivider()
            ToeicListRow(
                iconRes = R.drawable.ic_info,
                label = stringResource(id = R.string.profile_label_version),
                value = versionName,
            )
        }

        if (viewer is Viewer.Member) {
            SecondaryButton(
                text = stringResource(id = R.string.profile_action_sign_out),
                onClick = { asksSignOut = true },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_log_out),
                        contentDescription = null,
                        modifier = Modifier.size(ButtonIconSize),
                    )
                },
            )
        }
    }
}

@Composable
private fun DevToolsSection(devTools: DevTools) {
    ToeicListSection(title = stringResource(id = R.string.dev_section_title)) {
        ToeicListRow(
            iconRes = R.drawable.ic_bug,
            label = stringResource(id = R.string.dev_action_test_crash),
            supportingText = stringResource(id = R.string.dev_body_test_crash),
            iconBackground = BlushTone.container,
            onClick = devTools.onTestCrash,
        )
        ToeicListDivider()
        ToeicListRow(
            iconRes = R.drawable.ic_info,
            label = stringResource(id = R.string.dev_action_test_non_fatal),
            supportingText = stringResource(id = R.string.dev_body_test_non_fatal),
            onClick = devTools.onTestNonFatal,
        )
        ToeicListDivider()
        ToeicListRow(
            iconRes = R.drawable.ic_copy,
            label = stringResource(id = R.string.dev_action_copy_push_token),
            supportingText = stringResource(id = R.string.dev_body_copy_push_token),
            iconBackground = PeachTone.container,
            onClick = devTools.onCopyPushToken,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFE7FAFF, heightDp = 1200)
@Composable
private fun ProfileContentMemberPreview() {
    ToeicSpaceTheme {
        ProfileContent(
            viewer = Viewer.Member(fullName = "Nguyễn Minh Anh", email = "minhanh@example.com"),
            profile =
                UserProfile(
                    fullName = "Nguyễn Minh Anh",
                    email = "minhanh@example.com",
                    targetScore = 650,
                    currentLevel = EnglishLevel.INTERMEDIATE,
                ),
            versionName = "1.0",
            onSignUpClick = {},
            onSignInClick = {},
            onAccountInfoClick = {},
            onChangePasswordClick = {},
            onSignOutClick = {},
            onTermsClick = {},
            onPrivacyClick = {},
            notificationsEnabled = true,
            devTools = DevTools(onTestCrash = {}, onTestNonFatal = {}, onCopyPushToken = {}),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFE7FAFF, heightDp = 900)
@Composable
private fun ProfileContentGuestPreview() {
    ToeicSpaceTheme {
        ProfileContent(
            viewer = Viewer.Guest,
            profile = null,
            versionName = "1.0",
            onSignUpClick = {},
            onSignInClick = {},
            onAccountInfoClick = {},
            onChangePasswordClick = {},
            onSignOutClick = {},
            onTermsClick = {},
            onPrivacyClick = {},
        )
    }
}

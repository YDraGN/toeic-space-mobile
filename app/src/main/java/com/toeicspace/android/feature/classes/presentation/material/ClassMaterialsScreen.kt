package com.toeicspace.android.feature.classes.presentation.material

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.IconTile
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.ScrollToTopButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicSnackbarHost
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.classes.domain.AssignmentFile
import com.toeicspace.android.feature.classes.domain.ClassMaterial
import com.toeicspace.android.feature.classes.domain.MaterialKind
import com.toeicspace.android.feature.classes.presentation.assignment.AssignmentMaxWidth
import com.toeicspace.android.feature.classes.presentation.components.ClassesPageBackground
import com.toeicspace.android.feature.classes.presentation.components.ClassesTopBar
import com.toeicspace.android.feature.classes.presentation.components.RowSpinner
import com.toeicspace.android.feature.classes.presentation.components.classMessageRes
import com.toeicspace.android.feature.classes.presentation.components.isNotFound
import com.toeicspace.android.feature.classes.presentation.components.sessionShortDayText
import com.toeicspace.android.feature.classes.presentation.components.staleBannerError
import java.time.Instant

private const val HTTP_FORBIDDEN = 403

data class ClassMaterialsActions(
    val onBackClick: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onScopeSelect: (MaterialScope) -> Unit = {},
    val onOpen: (ClassMaterial) -> Unit = {},
    val onDownload: (ClassMaterial) -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

@Composable
internal fun ClassMaterialsRoute(
    onBackClick: () -> Unit,
    viewModel: ClassMaterialsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.openUrls.collect { url ->
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
            } catch (_: ActivityNotFoundException) {
                viewModel.onUrlNotOpened()
            }
        }
    }
    ClassMaterialsScreen(
        state = state,
        actions =
            ClassMaterialsActions(
                onBackClick = onBackClick,
                onRefresh = viewModel::onRefresh,
                onRetry = viewModel::onRetry,
                onScopeSelect = viewModel::onScopeSelect,
                onOpen = viewModel::onOpen,
                onDownload = viewModel::onDownload,
                onMessageShown = viewModel::onMessageShown,
            ),
    )
}

/** What the teacher shared, for the whole class or for one session. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClassMaterialsScreen(
    state: ClassMaterialsUiState,
    actions: ClassMaterialsActions,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = state.message?.let { stringResource(it.textRes()) }
    LaunchedEffect(state.message) {
        if (messageText == null) return@LaunchedEffect
        snackbarHostState.showSnackbar(messageText)
        actions.onMessageShown()
    }
    ClassesPageBackground(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { ToeicSnackbarHost(snackbarHostState) },
            topBar = {
                ClassesTopBar(
                    title = stringResource(R.string.material_title_list),
                    onBackClick = actions.onBackClick,
                )
            },
        ) { innerPadding ->
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = actions.onRefresh,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
            ) {
                val error = state.error
                when {
                    state.materials != null -> MaterialList(state = state, actions = actions)
                    error != null && !state.isLoading ->
                        ErrorState(
                            error = error,
                            onRetry = actions.onRetry.takeUnless { error.isNotFound },
                            title = stringResource(R.string.material_title_error),
                            body =
                                stringResource(
                                    if (error.isNotFound) {
                                        R.string.material_error_gone
                                    } else {
                                        error.classMessageRes()
                                    },
                                ),
                        )
                    else -> LoadingState(message = stringResource(R.string.material_label_loading))
                }
            }
        }
    }
}

@Composable
private fun MaterialList(
    state: ClassMaterialsUiState,
    actions: ClassMaterialsActions,
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier.widthIn(max = AssignmentMaxWidth).fillMaxSize(),
            contentPadding =
                PaddingValues(
                    start = Spacing.md,
                    end = Spacing.md,
                    top = Spacing.sm,
                    bottom = Spacing.xl,
                ),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            state.error?.let { error ->
                item(key = "stale") {
                    OfflineBanner(error = error.staleBannerError, onRetry = actions.onRetry)
                }
            }
            if (!state.materials.isNullOrEmpty()) {
                item(key = "filters") {
                    ScopeRow(selected = state.scope, onSelect = actions.onScopeSelect)
                }
            }
            if (state.visible.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        title = stringResource(state.scope.emptyTitleRes),
                        body = stringResource(R.string.material_body_empty),
                        fullScreen = false,
                        mascotResId = R.drawable.oy2_waiting,
                    )
                }
            }
            materialItems(state = state, actions = actions)
        }
        ScrollToTopButton(state = listState)
    }
}

private fun LazyListScope.materialItems(
    state: ClassMaterialsUiState,
    actions: ClassMaterialsActions,
) {
    if (state.scope != MaterialScope.SESSION) {
        items(items = state.visible, key = { it.id }) { material ->
            MaterialCard(
                material = material,
                place = state.sessions.find { it.id == material.sessionId }?.title,
                state = state,
                actions = actions,
            )
        }
        return
    }
    state.sessionGroups.forEach { group ->
        item(key = "session-${group.sessionId}") {
            Text(
                text =
                    group.session?.let {
                        stringResource(
                            R.string.material_label_session,
                            it.title,
                            it.startAt.sessionShortDayText(),
                        )
                    } ?: stringResource(R.string.material_scope_session),
                style = AppTextStyles.SectionTitle,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        items(items = group.materials, key = { it.id }) { material ->
            MaterialCard(material = material, place = null, state = state, actions = actions)
        }
    }
}

@Composable
private fun ScopeRow(
    selected: MaterialScope,
    onSelect: (MaterialScope) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        MaterialScope.entries.forEach { scope ->
            ToeicFilterChip(
                text = stringResource(scope.labelRes),
                selected = scope == selected,
                onClick = { onSelect(scope) },
            )
        }
    }
}

/** Tapping the card opens the material; a file can also be saved. */
@Composable
private fun MaterialCard(
    material: ClassMaterial,
    place: String?,
    state: ClassMaterialsUiState,
    actions: ClassMaterialsActions,
) {
    val colors = MaterialTheme.colorScheme
    ToeicCard(
        modifier = Modifier.fillMaxWidth().testTag(TestTags.MATERIAL_CARD),
        onClick = { actions.onOpen(material) },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(iconRes = material.kind.iconRes, tone = material.kind.tone)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = material.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                )
                Text(
                    text =
                        listOfNotNull(stringResource(material.kind.labelRes), place)
                            .joinToString(" · "),
                    style = AppTextStyles.Caption,
                    color = colors.onSurfaceVariant,
                )
            }
            if (state.openingId == material.id) {
                RowSpinner()
            } else if (material.file != null) {
                ToeicIconButton(
                    onClick = { actions.onDownload(material) },
                    enabled = state.openingId == null,
                    contentDescription =
                        stringResource(R.string.material_cd_download, material.title),
                ) {
                    Icon(painterResource(R.drawable.ic_download), contentDescription = null)
                }
            }
        }
        material.description?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@get:StringRes
private val MaterialScope.labelRes: Int
    get() =
        when (this) {
            MaterialScope.ALL -> R.string.material_scope_all
            MaterialScope.GENERAL -> R.string.material_scope_general
            MaterialScope.SESSION -> R.string.material_scope_session
        }

@get:StringRes
private val MaterialScope.emptyTitleRes: Int
    get() =
        when (this) {
            MaterialScope.ALL -> R.string.material_title_empty
            MaterialScope.GENERAL -> R.string.material_title_empty_general
            MaterialScope.SESSION -> R.string.material_title_empty_session
        }

@get:StringRes
private val MaterialKind.labelRes: Int
    get() =
        when (this) {
            MaterialKind.LINK -> R.string.material_kind_link
            MaterialKind.DOCUMENT -> R.string.material_kind_document
            MaterialKind.IMAGE -> R.string.material_kind_image
            MaterialKind.AUDIO -> R.string.material_kind_audio
            MaterialKind.VIDEO -> R.string.material_kind_video
        }

@get:DrawableRes
private val MaterialKind.iconRes: Int
    get() =
        when (this) {
            MaterialKind.LINK -> R.drawable.ic_link
            MaterialKind.DOCUMENT -> R.drawable.ic_file_text
            MaterialKind.IMAGE -> R.drawable.ic_eye
            MaterialKind.AUDIO -> R.drawable.ic_headphones
            MaterialKind.VIDEO -> R.drawable.ic_video
        }

private val MaterialKind.tone: TagTone
    @Composable @ReadOnlyComposable
    get() =
        when (this) {
            MaterialKind.LINK -> MintTone
            MaterialKind.DOCUMENT -> PeachTone
            MaterialKind.IMAGE -> BlushTone
            MaterialKind.AUDIO -> SkyTone
            MaterialKind.VIDEO -> LilacTone
        }

@StringRes
private fun MaterialMessage.textRes(): Int =
    when (this) {
        MaterialMessage.NoViewer -> R.string.assignment_error_no_viewer
        is MaterialMessage.Failed -> {
            val isTakenBack =
                error.isNotFound || (error as? AppError.Server)?.status == HTTP_FORBIDDEN
            if (isTakenBack) R.string.material_error_gone else error.classMessageRes()
        }
    }

private fun previewMaterial(
    id: String,
    title: String,
    kind: MaterialKind,
    sessionId: String? = null,
) = ClassMaterial(
    id = id,
    title = title,
    description = "Xem trước khi đến lớp.".takeIf { kind == MaterialKind.DOCUMENT },
    kind = kind,
    sessionId = sessionId,
    file = AssignmentFile(id, "$title.pdf", 240_000).takeUnless { kind == MaterialKind.LINK },
    linkUrl = null,
    createdAt = Instant.EPOCH,
)

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ClassMaterialsScreenPreview() {
    ToeicSpaceTheme {
        ClassMaterialsScreen(
            state =
                ClassMaterialsUiState(
                    isLoading = false,
                    materials =
                        listOf(
                            previewMaterial("m1", "Từ vựng Part 5", MaterialKind.DOCUMENT),
                            previewMaterial("m2", "Bài nghe Part 3", MaterialKind.AUDIO, "s1"),
                            previewMaterial("m3", "Từ điển Cambridge", MaterialKind.LINK),
                        ),
                ),
            actions = ClassMaterialsActions(),
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ClassMaterialsEmptyPreview() {
    ToeicSpaceTheme {
        ClassMaterialsScreen(
            state = ClassMaterialsUiState(isLoading = false, materials = emptyList()),
            actions = ClassMaterialsActions(),
        )
    }
}

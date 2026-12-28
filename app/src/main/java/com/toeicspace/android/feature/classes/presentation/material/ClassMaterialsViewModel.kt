package com.toeicspace.android.feature.classes.presentation.material

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.Clock
import com.toeicspace.android.feature.classes.domain.ClassMaterial
import com.toeicspace.android.feature.classes.domain.ClassMaterialRepository
import com.toeicspace.android.feature.classes.domain.ClassSession
import com.toeicspace.android.feature.classes.domain.ClassSessionRepository
import com.toeicspace.android.feature.classes.domain.StudentClassRepository
import com.toeicspace.android.feature.classes.domain.sessionWindow
import com.toeicspace.android.feature.classes.navigation.ClassMaterialsDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

private const val HTTP_NOT_FOUND = 404

enum class MaterialScope {
    ALL,
    GENERAL,
    SESSION,
}

/** [session] is null for what belongs to the whole class, or while its session is unknown. */
data class MaterialGroup(
    val sessionId: String?,
    val session: ClassSession?,
    val materials: List<ClassMaterial>,
)

/** One-shot texts for the snackbar. */
sealed interface MaterialMessage {
    data object NoViewer : MaterialMessage

    data class Failed(
        val error: AppError,
    ) : MaterialMessage
}

data class ClassMaterialsUiState(
    /** Null until they are loaded. */
    val materials: List<ClassMaterial>? = null,
    /** Only used to name the groups; the page works without them. */
    val sessions: List<ClassSession> = emptyList(),
    val scope: MaterialScope = MaterialScope.ALL,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    /** The file whose address is being asked for. */
    val openingId: String? = null,
    val message: MaterialMessage? = null,
) {
    val visible: List<ClassMaterial>
        get() =
            materials.orEmpty().filter {
                when (scope) {
                    MaterialScope.ALL -> true
                    MaterialScope.GENERAL -> it.sessionId == null
                    MaterialScope.SESSION -> it.sessionId != null
                }
            }

    /** Latest session first; those whose date is unknown come last. */
    val sessionGroups: List<MaterialGroup>
        get() {
            val byId = sessions.associateBy { it.id }
            return visible
                .groupBy { it.sessionId }
                .map { (id, materials) -> MaterialGroup(id, byId[id], materials) }
                .sortedByDescending { it.session?.startAt ?: Instant.MIN }
        }
}

@HiltViewModel
class ClassMaterialsViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: ClassMaterialRepository,
        private val classRepository: StudentClassRepository,
        private val sessionRepository: ClassSessionRepository,
        private val clock: Clock,
    ) : ViewModel() {
        /** Unknown when coming from a notification, which only names the material. */
        private var classId: String? = savedStateHandle[ClassMaterialsDestination.ARG_CLASS_ID]
        private val materialId: String? =
            savedStateHandle[ClassMaterialsDestination.ARG_MATERIAL_ID]

        private val _uiState = MutableStateFlow(ClassMaterialsUiState())
        val uiState: StateFlow<ClassMaterialsUiState> = _uiState.asStateFlow()

        private val _openUrls = Channel<String>(Channel.BUFFERED)

        /** Addresses to hand to the browser or another app. */
        val openUrls: Flow<String> = _openUrls.receiveAsFlow()

        private var loadJob: Job? = null

        init {
            load()
        }

        fun onRefresh() {
            _uiState.update { it.copy(isRefreshing = true) }
            load()
        }

        fun onRetry() {
            _uiState.update { it.copy(isLoading = it.materials == null, error = null) }
            load()
        }

        fun onScopeSelect(scope: MaterialScope) = _uiState.update { it.copy(scope = scope) }

        fun onMessageShown() = _uiState.update { it.copy(message = null) }

        fun onUrlNotOpened() = _uiState.update { it.copy(message = MaterialMessage.NoViewer) }

        fun onOpen(material: ClassMaterial) {
            if (material.file == null) {
                val url = material.linkUrl ?: return onUrlNotOpened()
                viewModelScope.launch { _openUrls.send(url) }
            } else {
                openFile(material.id, repository::getViewUrl)
            }
        }

        fun onDownload(material: ClassMaterial) = openFile(material.id, repository::getDownloadUrl)

        private fun openFile(
            id: String,
            getUrl: suspend (classId: String, materialId: String) -> AppResult<String>,
        ) {
            val classId = classId ?: return
            if (_uiState.value.openingId != null) return
            _uiState.update { it.copy(openingId = id) }
            viewModelScope.launch {
                val result = getUrl(classId, id)
                _uiState.update { it.copy(openingId = null) }
                when (result) {
                    is AppResult.Success -> _openUrls.send(result.data)
                    is AppResult.Failure ->
                        _uiState.update {
                            it.copy(message = MaterialMessage.Failed(result.error))
                        }
                }
            }
        }

        private fun load() {
            loadJob?.cancel()
            loadJob =
                viewModelScope.launch {
                    val result = loadMaterials()
                    _uiState.update {
                        val loaded = it.copy(isLoading = false, isRefreshing = false)
                        when (result) {
                            is AppResult.Success ->
                                loaded.copy(materials = result.data, error = null)
                            is AppResult.Failure -> loaded.copy(error = result.error)
                        }
                    }
                    val id = classId
                    if (id != null &&
                        _uiState.value.materials
                            .orEmpty()
                            .any { it.sessionId != null }
                    ) {
                        loadSessions(id)
                    }
                }
        }

        private suspend fun loadMaterials(): AppResult<List<ClassMaterial>> {
            val id =
                classId ?: when (val found = findClass()) {
                    is AppResult.Failure -> return found
                    is AppResult.Success ->
                        found.data ?: return AppResult.Failure(
                            AppError.Server(code = null, status = HTTP_NOT_FOUND),
                        )
                }
            classId = id
            return repository.getMaterials(id)
        }

        private suspend fun findClass(): AppResult<String?> {
            val materialId = materialId ?: return AppResult.Success(null)
            return when (val classes = classRepository.getMyClasses()) {
                is AppResult.Failure -> classes
                is AppResult.Success ->
                    repository.findClass(materialId, classes.data.map { it.id })
            }
        }

        /** Failing is not worth a message: the groups are then named without their session. */
        private suspend fun loadSessions(classId: String) {
            val cached = sessionRepository.cachedSessions(classId).orEmpty()
            if (cached.isNotEmpty()) _uiState.update { it.copy(sessions = cached) }
            val needed =
                _uiState.value.materials
                    .orEmpty()
                    .mapNotNull { it.sessionId }
            if (cached.map { it.id }.containsAll(needed)) return
            val studentClass =
                classRepository.cachedClass(classId)
                    ?: (classRepository.getMyClass(classId) as? AppResult.Success)?.data
                    ?: return
            val zone = ZoneId.systemDefault()
            val window =
                sessionWindow(
                    startDate = studentClass.startDate,
                    endDate = studentClass.endDate,
                    today = Instant.ofEpochMilli(clock.nowMillis()).atZone(zone).toLocalDate(),
                    zone = zone,
                )
            val result = sessionRepository.getSessions(classId, window.from, window.to)
            if (result is AppResult.Success) _uiState.update { it.copy(sessions = result.data) }
        }
    }

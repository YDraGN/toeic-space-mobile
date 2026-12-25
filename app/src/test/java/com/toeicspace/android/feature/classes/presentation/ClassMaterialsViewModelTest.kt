package com.toeicspace.android.feature.classes.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.classes.domain.AssignmentFile
import com.toeicspace.android.feature.classes.domain.ClassMaterial
import com.toeicspace.android.feature.classes.domain.ClassMaterialRepository
import com.toeicspace.android.feature.classes.domain.ClassResults
import com.toeicspace.android.feature.classes.domain.ClassResultsRepository
import com.toeicspace.android.feature.classes.domain.MaterialKind
import com.toeicspace.android.feature.classes.presentation.material.ClassMaterialsViewModel
import com.toeicspace.android.feature.classes.presentation.material.MaterialMessage
import com.toeicspace.android.feature.classes.presentation.material.MaterialScope
import com.toeicspace.android.feature.classes.presentation.result.ClassResultsViewModel
import com.toeicspace.android.testing.FakeClassSessionRepository
import com.toeicspace.android.testing.FakeStudentClassRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.testClass
import com.toeicspace.android.testing.testSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class ClassMaterialsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val classes = FakeStudentClassRepository()
    private val sessions = FakeClassSessionRepository()
    private var materials: AppResult<List<ClassMaterial>> = AppResult.Success(emptyList())
    private var foundClass: String? = null
    private var urlError: AppError? = null
    private val loadedClasses = mutableListOf<String>()

    private val repository =
        object : ClassMaterialRepository {
            override suspend fun getMaterials(classId: String): AppResult<List<ClassMaterial>> {
                loadedClasses += classId
                return materials
            }

            override suspend fun findClass(
                materialId: String,
                classIds: List<String>,
            ) = AppResult.Success(foundClass?.takeIf { it in classIds })

            override suspend fun getViewUrl(
                classId: String,
                materialId: String,
            ) = url("view/$materialId")

            override suspend fun getDownloadUrl(
                classId: String,
                materialId: String,
            ) = url("download/$materialId")

            private fun url(path: String): AppResult<String> =
                urlError?.let { AppResult.Failure(it) } ?: AppResult.Success("https://f.test/$path")
        }

    private fun viewModel(
        classId: String? = "c1",
        materialId: String? = null,
    ) = ClassMaterialsViewModel(
        SavedStateHandle(mapOf("classId" to classId, "materialId" to materialId)),
        repository,
        classes,
        sessions,
        clock = { 0L },
    )

    private fun material(
        id: String,
        sessionId: String? = null,
        link: String? = null,
    ) = ClassMaterial(
        id = id,
        title = id,
        description = null,
        kind = if (link == null) MaterialKind.DOCUMENT else MaterialKind.LINK,
        sessionId = sessionId,
        file = AssignmentFile(id, "$id.pdf", 1).takeIf { link == null },
        linkUrl = link,
        createdAt = Instant.EPOCH,
    )

    @Test
    fun `materials are filtered and grouped by session, latest first`() {
        materials =
            AppResult.Success(
                listOf(
                    material("m1"),
                    material("m2", "s1"),
                    material("m3", "s2"),
                    material("m4", "?"),
                ),
            )
        classes.detail = AppResult.Success(testClass("c1"))
        sessions.sessions =
            AppResult.Success(
                listOf(
                    testSession("s1", Instant.ofEpochSecond(10)),
                    testSession("s2", Instant.ofEpochSecond(20)),
                ),
            )
        val viewModel = viewModel()

        viewModel.onScopeSelect(MaterialScope.GENERAL)
        assertEquals(
            listOf("m1"),
            viewModel.uiState.value.visible
                .map { it.id },
        )

        viewModel.onScopeSelect(MaterialScope.SESSION)
        assertEquals(
            listOf("s2", "s1", "?"),
            viewModel.uiState.value.sessionGroups
                .map { it.sessionId },
        )
    }

    @Test
    fun `sessions are not asked for when no material needs them`() {
        materials = AppResult.Success(listOf(material("m1")))
        viewModel()
        assertEquals(0, sessions.sessionCalls)
    }

    @Test
    fun `from a notification the class is looked up first`() {
        classes.list = AppResult.Success(listOf(testClass("c1"), testClass("c2")))
        foundClass = "c2"
        val viewModel = viewModel(classId = null, materialId = "m1")

        assertEquals(listOf("c2"), loadedClasses)
        assertNotNull(viewModel.uiState.value.materials)
    }

    @Test
    fun `a material in none of the classes is not found`() {
        classes.list = AppResult.Success(listOf(testClass("c1")))
        val viewModel = viewModel(classId = null, materialId = "m1")

        assertEquals(404, (viewModel.uiState.value.error as AppError.Server).status)
        assertNull(viewModel.uiState.value.materials)
    }

    @Test
    fun `a link opens as it is and a file through a fresh address`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onOpen(material("m1", link = "https://x.y"))
            assertEquals("https://x.y", viewModel.openUrls.first())
            viewModel.onOpen(material("m2"))
            assertEquals("https://f.test/view/m2", viewModel.openUrls.first())
            viewModel.onDownload(material("m2"))
            assertEquals("https://f.test/download/m2", viewModel.openUrls.first())
        }

    @Test
    fun `a file that cannot be opened says why`() {
        val viewModel = viewModel()
        urlError = AppError.Network

        viewModel.onOpen(material("m2"))

        assertEquals(
            MaterialMessage.Failed(AppError.Network),
            viewModel.uiState.value.message,
        )
        assertNull(viewModel.uiState.value.openingId)
    }

    @Test
    fun `results stay on screen when refreshing fails`() {
        val loaded = ClassResults(null, 0, 0, 0, null, emptyList(), emptyList(), emptyList())
        var answer: AppResult<ClassResults> = AppResult.Success(loaded)
        val results =
            object : ClassResultsRepository {
                override suspend fun getResults(classId: String) = answer
            }
        val viewModel = ClassResultsViewModel(SavedStateHandle(mapOf("classId" to "c1")), results)

        answer = AppResult.Failure(AppError.Network)
        viewModel.onRefresh()

        assertEquals(loaded, viewModel.uiState.value.results)
        assertEquals(AppError.Network, viewModel.uiState.value.error)
    }
}

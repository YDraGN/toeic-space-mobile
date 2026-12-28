package com.toeicspace.android.feature.studytools.presentation

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.feature.studytools.alarm.FakeStudyCatalog
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.domain.StudyItem
import com.toeicspace.android.feature.studytools.domain.StudyKind
import com.toeicspace.android.feature.studytools.domain.StudyStatus
import com.toeicspace.android.feature.studytools.presentation.content.ContentPickerViewModel
import com.toeicspace.android.feature.studytools.presentation.content.LessonFilter
import com.toeicspace.android.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ContentPickerViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val done = item("a", StudyStatus.DONE)
    private val doing = item("b", StudyStatus.DOING)
    private val locked = item("c", StudyStatus.LOCKED)
    private val catalog =
        FakeStudyCatalog().apply {
            groups = mapOf("1" to listOf(done, doing, locked), "2" to emptyList())
        }
    private val viewModel = ContentPickerViewModel(catalog)
    private val state get() = viewModel.uiState.value

    private fun item(
        id: String,
        status: StudyStatus,
    ) = StudyItem(StudyContent(StudyKind.PART, id = id, group = "1", title = id), status)

    @Test
    fun `it opens beside the chosen lesson`() {
        catalog.groups = mapOf("1" to emptyList(), "2" to listOf(done))
        viewModel.open(selected = StudyContent(StudyKind.PART, "a", group = "2"), opensKind = true)
        assertEquals(StudyKind.PART, state.kind)
        assertEquals("2", state.group)
        assertFalse(state.isLoading)
    }

    @Test
    fun `lessons are filtered by what is done`() {
        viewModel.open(selected = null, opensKind = false)
        assertNull(state.kind)
        viewModel.onKindClick(StudyKind.PART)
        assertTrue(state.canFilter)
        viewModel.onFilterClick(LessonFilter.DONE)
        assertEquals(listOf(done), state.visibleItems)
        viewModel.onFilterClick(LessonFilter.NOT_DONE)
        assertEquals(listOf(doing, locked), state.visibleItems)
    }

    @Test
    fun `a locked lesson cannot be chosen and a finished one is studied again`() {
        viewModel.onKindClick(StudyKind.PART)
        viewModel.onItemClick(locked)
        assertNull(state.selected)
        viewModel.onItemClick(done)
        assertTrue(state.isStudyingAgain)
    }

    @Test
    fun `the next lesson of a part follows the chosen part`() {
        viewModel.onKindClick(StudyKind.PART)
        viewModel.onNextClick()
        assertEquals("1", state.selected?.group)
        viewModel.onGroupClick("2")
        assertEquals("2", state.selected?.group)
        assertTrue(state.selected?.isNext == true)
    }

    @Test
    fun `an error can be tried again`() {
        catalog.error = AppError.Network
        viewModel.onKindClick(StudyKind.PART)
        assertEquals(AppError.Network, state.error)
        catalog.error = null
        viewModel.onRetry()
        assertNull(state.error)
        assertEquals(3, state.visibleItems.size)
    }
}

package com.toeicspace.android.feature.vocabulary.presentation

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.vocabulary.domain.AiFillResult
import com.toeicspace.android.feature.vocabulary.domain.LibraryFilter
import com.toeicspace.android.feature.vocabulary.domain.LibraryWord
import com.toeicspace.android.feature.vocabulary.domain.WordField
import com.toeicspace.android.feature.vocabulary.domain.WordOrigin
import com.toeicspace.android.feature.vocabulary.presentation.library.AiFillStatus
import com.toeicspace.android.feature.vocabulary.presentation.library.LibraryDialog
import com.toeicspace.android.feature.vocabulary.presentation.library.LibraryMessage
import com.toeicspace.android.feature.vocabulary.presentation.library.LibraryViewModel
import com.toeicspace.android.feature.vocabulary.presentation.library.SEARCH_DEBOUNCE_MILLIS
import com.toeicspace.android.testing.FakeLibraryRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.TestUser
import com.toeicspace.android.testing.WordsRequest
import com.toeicspace.android.testing.testWord
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository = FakeLibraryRepository()

    private fun TestScope.started(signedIn: Boolean = true) =
        LibraryViewModel(
            repository = repository,
            sessionRepository =
                FakeSessionRepository(
                    isOnboardingCompleted = true,
                    user = TestUser.takeIf { signedIn },
                    isGuest = !signedIn,
                ),
        ).also { runCurrent() }

    @Test
    fun `guests are asked to sign in and nothing is loaded`() =
        runTest(mainDispatcherRule.testDispatcher) {
            assertEquals(false, started(signedIn = false).uiState.value.isSignedIn)
            assertTrue(repository.requests.isEmpty())
            assertEquals(0, repository.bookLoads)
        }

    @Test
    fun `the first page loads with the counts, more pages are appended`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            viewModel.onFilterSelect(LibraryFilter.Unfiled)
            runCurrent()
            assertEquals(
                3,
                viewModel.uiState.value.library
                    ?.total,
            )
            assertEquals(2, viewModel.uiState.value.words.size)

            viewModel.onLoadMore()
            runCurrent()

            val state = viewModel.uiState.value
            assertEquals(listOf("w1", "w2", "w3"), state.words.map { it.word.id })
            assertFalse(state.hasMore)
        }

    private fun word(
        id: String,
        origin: WordOrigin,
    ) = LibraryWord(testWord(id), savedWordId = "s-$id", origin = origin)

    private fun ids(viewModel: LibraryViewModel) =
        viewModel.uiState.value.words
            .map { it.word.id }

    @Test
    fun `words stand under the place they came from, each list opens on its own`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.words =
                listOf(
                    word("w1", WordOrigin.GRAMMAR),
                    word("w2", WordOrigin.NEWS),
                    word("w3", WordOrigin.GRAMMAR),
                )
            val viewModel = started()
            val sections = viewModel.uiState.value.sections
            assertEquals(listOf(WordOrigin.NEWS, WordOrigin.GRAMMAR), sections.map { it.origin })

            viewModel.onFilterSelect(LibraryFilter.Origin(WordOrigin.GRAMMAR))
            runCurrent()

            assertEquals(listOf("w1", "w3"), ids(viewModel))
            assertEquals(1, repository.bookLoads)
        }

    @Test
    fun `an open list left without words closes`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.words = listOf(word("w1", WordOrigin.NEWS), word("w2", WordOrigin.VIDEO))
            val viewModel = started()
            viewModel.onFilterSelect(LibraryFilter.Origin(WordOrigin.NEWS))
            repository.words = repository.words.drop(1)
            viewModel.onRefresh()
            runCurrent()

            assertEquals(LibraryFilter.Sections, viewModel.uiState.value.filter)
            assertEquals(listOf("w2"), ids(viewModel))
        }

    @Test
    fun `all words are shuffled, the order holds until the next shuffle`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val all = (1..40).map { "w$it" }
            repository.words = all.map { word(it, WordOrigin.NEWS) }
            val viewModel = started()
            viewModel.onFilterSelect(LibraryFilter.All)
            runCurrent()
            val first = ids(viewModel)
            assertNotEquals(all, first)
            assertEquals(all.toSet(), first.toSet())

            repository.words = repository.words.drop(1)
            viewModel.onRefresh()
            runCurrent()
            assertEquals(first - "w1", ids(viewModel))

            viewModel.onShuffle()
            assertNotEquals(first - "w1", ids(viewModel))
        }

    @Test
    fun `searching the whole book asks the server nothing`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            viewModel.onQueryChange("W2")
            runCurrent()

            assertEquals(listOf("w2"), ids(viewModel))
            assertEquals(1, repository.bookLoads)
            assertTrue(repository.requests.isEmpty())
        }

    @Test
    fun `typing searches once, after a pause`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            viewModel.onFilterSelect(LibraryFilter.Unfiled)
            runCurrent()
            repository.requests.clear()

            viewModel.onQueryChange("a")
            viewModel.onQueryChange("ag ")
            runCurrent()
            assertTrue(repository.requests.isEmpty())
            advanceTimeBy(SEARCH_DEBOUNCE_MILLIS + 1)

            assertEquals(
                listOf(WordsRequest(LibraryFilter.Unfiled, "ag", 1)),
                repository.requests,
            )
        }

    @Test
    fun `mistakes ignore the search text`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            viewModel.onQueryChange("ag")
            viewModel.onFilterSelect(LibraryFilter.Mistakes)
            runCurrent()

            assertEquals(WordsRequest(LibraryFilter.Mistakes, "", 1), repository.requests.last())
        }

    @Test
    fun `a failed refresh keeps the words on screen`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            repository.wordsFailure = AppResult.Failure(AppError.Network)
            viewModel.onRefresh()
            runCurrent()

            val state = viewModel.uiState.value
            assertEquals(3, state.words.size)
            assertEquals(AppError.Network, state.error)
            assertFalse(state.isRefreshing)
        }

    @Test
    fun `a new folder is opened, a taken name stays in the dialog`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            viewModel.onCreateFolderClick()
            repository.failure =
                AppResult.Failure(AppError.Server(code = "FOLDER_NAME_TAKEN", status = 409))
            viewModel.onFolderNameSubmit("Part 7")
            runCurrent()
            assertTrue((viewModel.uiState.value.dialog as LibraryDialog.EditFolder).nameTaken)
            assertNull(viewModel.uiState.value.message)

            repository.failure = null
            viewModel.onFolderNameSubmit("Part 5")
            runCurrent()
            assertNull(viewModel.uiState.value.dialog)
            assertEquals(LibraryFilter.Folder("new"), viewModel.uiState.value.filter)
        }

    @Test
    fun `deleting the open folder goes back to the sections`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            viewModel.onFilterSelect(LibraryFilter.Folder("f1"))
            viewModel.onDeleteFolderClick()
            viewModel.onDeleteFolderConfirm()
            runCurrent()

            assertEquals(listOf("deleteFolder:f1"), repository.changes)
            assertEquals(LibraryFilter.Sections, viewModel.uiState.value.filter)
        }

    @Test
    fun `a word is moved, noted and removed from its sheet`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            viewModel.onWordClick(repository.words.first())
            viewModel.onMoveWord("f1")
            runCurrent()
            assertEquals(
                "f1",
                viewModel.uiState.value.selected
                    ?.folderId,
            )

            viewModel.onNoteSave("nhớ")
            runCurrent()
            assertEquals(LibraryMessage.NOTE_SAVED, viewModel.uiState.value.message)

            viewModel.onRemoveWordClick()
            viewModel.onRemoveWordConfirm()
            runCurrent()
            assertNull(viewModel.uiState.value.selected)
            assertEquals(listOf("move:s-w1:f1", "note:s-w1:nhớ", "remove:s-w1"), repository.changes)
        }

    @Test
    fun `a mistake is saved from its sheet, a failed change says so`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            viewModel.onWordClick(LibraryWord(testWord("w9"), savedWordId = null, mistakeCount = 2))
            repository.failure = AppResult.Failure(AppError.Network)
            viewModel.onSaveMistake()
            runCurrent()
            assertEquals(LibraryMessage.ACTION_FAILED, viewModel.uiState.value.message)

            repository.failure = null
            viewModel.onSaveMistake()
            runCurrent()
            val selected = viewModel.uiState.value.selected
            assertEquals("s-w9", selected?.savedWordId)
            assertEquals(2, selected?.mistakeCount)
        }

    private val customWord =
        LibraryWord(testWord("w1").copy(example = null), savedWordId = "s-w1", isCustom = true)

    @Test
    fun `an AI fill adds to the open word and keeps a folder chosen meanwhile`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val gate = CompletableDeferred<Unit>()
            repository.words = listOf(customWord)
            repository.aiFillGate = gate
            repository.aiFillResult =
                AppResult.Success(
                    AiFillResult(testWord("w1").copy(example = "New."), listOf(WordField.EXAMPLE)),
                )
            val viewModel = started()
            viewModel.onWordClick(customWord)

            viewModel.onAiFill()
            viewModel.onAiFill()
            runCurrent()
            viewModel.onMoveWord("f1")
            runCurrent()
            repository.bookLoads = 0
            gate.complete(Unit)
            runCurrent()

            assertEquals(1, repository.changes.count { it == "aiFill:s-w1" })
            val state = viewModel.uiState.value
            assertEquals("New.", state.selected?.word?.example)
            assertEquals("f1", state.selected?.folderId)
            assertEquals(AiFillStatus.Done(listOf(WordField.EXAMPLE)), state.aiFill?.status)
            assertEquals(1, repository.bookLoads)
        }

    @Test
    fun `a failed AI fill can be tried again and is gone with the sheet`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val busy = AppError.Server(code = "RATE_LIMITED", status = 429)
            repository.aiFillResult = AppResult.Failure(busy)
            val viewModel = started()
            viewModel.onWordClick(customWord)
            viewModel.onAiFill()
            runCurrent()
            assertEquals(
                AiFillStatus.Failed(busy),
                viewModel.uiState.value.aiFill
                    ?.status,
            )

            viewModel.onAiFill()
            runCurrent()
            assertEquals(2, repository.changes.size)

            viewModel.onWordDismiss()
            assertNull(viewModel.uiState.value.aiFill)
        }

    @Test
    fun `AI is only for private words with a blank field`() {
        assertTrue(customWord.canAiFill)
        assertFalse(customWord.copy(isCustom = false).canAiFill)
        val full = testWord("w1").copy(definitionEn = "a word", exampleVi = "Ví dụ.")
        assertFalse(customWord.copy(word = full).canAiFill)
    }
}

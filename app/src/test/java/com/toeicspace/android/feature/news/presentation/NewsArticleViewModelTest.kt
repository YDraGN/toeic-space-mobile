package com.toeicspace.android.feature.news.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.news.domain.LocalReaderMode
import com.toeicspace.android.feature.news.domain.NewsProgress
import com.toeicspace.android.feature.news.domain.NewsReaderSettings
import com.toeicspace.android.feature.news.domain.NewsReadingMode
import com.toeicspace.android.feature.news.domain.ReaderLook
import com.toeicspace.android.feature.news.domain.ReaderStyle
import com.toeicspace.android.feature.news.domain.WordLookup
import com.toeicspace.android.feature.news.navigation.NewsArticleDestination
import com.toeicspace.android.feature.news.presentation.article.NewsArticleViewModel
import com.toeicspace.android.feature.news.presentation.article.READING_SYNC_EVERY_SECONDS
import com.toeicspace.android.feature.vocabulary.domain.WordSaveState
import com.toeicspace.android.feature.vocabulary.domain.WordSaver
import com.toeicspace.android.testing.FakeLibraryRepository
import com.toeicspace.android.testing.FakeNewsRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.TestUser
import com.toeicspace.android.testing.testNewsArticle
import com.toeicspace.android.testing.testReadingState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class NewsArticleViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository = FakeNewsRepository()
    private val library = FakeLibraryRepository()

    private fun TestScope.started(signedIn: Boolean = false): NewsArticleViewModel =
        NewsArticleViewModel(
            savedStateHandle = SavedStateHandle(mapOf(NewsArticleDestination.ARG_SLUG to "a1")),
            newsRepository = repository,
            sessionRepository =
                FakeSessionRepository(
                    isOnboardingCompleted = true,
                    user = if (signedIn) TestUser else null,
                    isGuest = !signedIn,
                ),
            wordSaver = WordSaver(library),
            applicationScope = backgroundScope,
        ).also { runCurrent() }

    @Test
    fun `guest reads without any signed-in call`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()

            val state = viewModel.uiState.value
            assertNotNull(state.article)
            assertFalse(state.isLoading)
            assertFalse(state.isSignedIn)
            assertEquals(NewsReadingMode.BILINGUAL, state.mode)
            assertEquals(0, repository.openCount)
            assertEquals(0, repository.mergeCount)
        }

    @Test
    fun `an article opened before is readable offline and says so`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.savedArticle = testNewsArticle("a1")
            repository.article = AppResult.Failure(AppError.Network)

            val state = started().uiState.value

            assertNotNull(state.article)
            assertEquals(AppError.Network, state.staleError)
            assertNull(state.error)
        }

    @Test
    fun `an unpublished article does not stay on screen from its copy`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.savedArticle = testNewsArticle("a1")
            val gone = AppError.Server(code = null, status = 404)
            repository.article = AppResult.Failure(gone)

            val state = started().uiState.value

            assertNull(state.article)
            assertEquals(gone, state.error)
        }

    @Test
    fun `marking a word as known offline is taken back and says why`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started(signedIn = true)
            repository.stateFailure = AppError.Network
            viewModel.onWordClick("workers", null)

            viewModel.onToggleKnown("workers")
            runCurrent()

            val state = viewModel.uiState.value
            assertTrue(state.knownWords.isEmpty())
            assertEquals(true, state.lookup?.knownFailed)
        }

    @Test
    fun `guest starts from the progress saved on this device`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.progress = mapOf("a1" to NewsProgress(done = true, readingSeconds = 80))

            val state = started().uiState.value

            assertTrue(state.done)
            assertEquals(80, state.readingSeconds)
        }

    @Test
    fun `member merges guest progress then opens the article`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.openResult =
                AppResult.Success(testReadingState("a1", done = true, readingSeconds = 120))

            val state = started(signedIn = true).uiState.value

            assertEquals(1, repository.mergeCount)
            assertEquals(1, repository.openCount)
            assertTrue(state.done)
            assertEquals(120, state.readingSeconds)
        }

    @Test
    fun `newer server mode wins over the device mode`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.localMode =
                LocalReaderMode(NewsReadingMode.VIETNAMESE, updatedAtMillis = 1_000)
            repository.openResult =
                AppResult.Success(
                    testReadingState(
                        "a1",
                        settings = NewsReaderSettings(mode = "english"),
                        settingsUpdatedAt = Instant.ofEpochMilli(2_000),
                    ),
                )

            assertEquals(NewsReadingMode.ENGLISH, started(signedIn = true).uiState.value.mode)
        }

    @Test
    fun `newer device mode wins over the server mode`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.localMode =
                LocalReaderMode(NewsReadingMode.VIETNAMESE, updatedAtMillis = 5_000)
            repository.openResult =
                AppResult.Success(
                    testReadingState(
                        "a1",
                        settings = NewsReaderSettings(mode = "english"),
                        settingsUpdatedAt = Instant.ofEpochMilli(2_000),
                    ),
                )

            assertEquals(NewsReadingMode.VIETNAMESE, started(signedIn = true).uiState.value.mode)
        }

    @Test
    fun `changing mode keeps the other server settings`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.openResult =
                AppResult.Success(
                    testReadingState(
                        "a1",
                        settings =
                            NewsReaderSettings(
                                mode = "bilingual",
                                palette = "sea",
                                fontSize = 20,
                            ),
                    ),
                )
            val viewModel = started(signedIn = true)

            viewModel.onModeSelect(NewsReadingMode.ENGLISH)
            runCurrent()

            val (seconds, settings) = repository.stateUpdates.single()
            assertNull(seconds)
            assertEquals(
                NewsReaderSettings(mode = "english", palette = "sea", fontSize = 20),
                settings,
            )
            assertEquals(NewsReadingMode.ENGLISH, repository.localMode?.mode)
        }

    @Test
    fun `vietnamese mode stays on the device`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started(signedIn = true)

            viewModel.onModeSelect(NewsReadingMode.VIETNAMESE)
            runCurrent()

            assertEquals(NewsReadingMode.VIETNAMESE, viewModel.uiState.value.mode)
            assertTrue(repository.stateUpdates.isEmpty())
            assertEquals(NewsReadingMode.VIETNAMESE, repository.localMode?.mode)
        }

    @Test
    fun `member reading clock is saved every interval and on pause`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started(signedIn = true)

            viewModel.onReadingResumed()
            advanceTimeBy(READING_SYNC_EVERY_SECONDS * 1_000L + 1)
            runCurrent()
            assertEquals(READING_SYNC_EVERY_SECONDS, repository.stateUpdates.last().first)

            advanceTimeBy(5_000L + 1)
            viewModel.onReadingPaused()
            runCurrent()
            assertEquals(READING_SYNC_EVERY_SECONDS + 5, repository.stateUpdates.last().first)
            assertEquals(2, repository.stateUpdates.size)

            // Paused: the clock does not move.
            advanceTimeBy(10_000L)
            assertEquals(READING_SYNC_EVERY_SECONDS + 5, viewModel.uiState.value.readingSeconds)
        }

    @Test
    fun `guest reading clock is kept on the device`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()

            viewModel.onReadingResumed()
            advanceTimeBy(3_000L + 1)
            viewModel.onReadingPaused()
            runCurrent()

            assertEquals(Triple("a1", 3, false), repository.guestRecords.single())
            assertTrue(repository.stateUpdates.isEmpty())
        }

    @Test
    fun `reaching the end completes once for a member`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started(signedIn = true)

            viewModel.onReachedEnd()
            runCurrent()
            viewModel.onReachedEnd()
            runCurrent()

            assertTrue(viewModel.uiState.value.done)
            assertEquals(1, repository.completeCount)
        }

    @Test
    fun `failed completion offers a retry`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.completeResult = AppResult.Failure(AppError.Network)
            val viewModel = started(signedIn = true)

            viewModel.onReachedEnd()
            runCurrent()
            assertTrue(viewModel.uiState.value.completeFailed)
            assertFalse(viewModel.uiState.value.done)

            repository.completeResult = AppResult.Success(testReadingState("a1", done = true))
            viewModel.onRetryComplete()
            runCurrent()
            assertTrue(viewModel.uiState.value.done)
            assertFalse(viewModel.uiState.value.completeFailed)
        }

    @Test
    fun `guest reaching the end is saved on the device`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()

            viewModel.onReachedEnd()
            runCurrent()

            assertTrue(viewModel.uiState.value.done)
            assertEquals(0, repository.completeCount)
            assertTrue(repository.guestRecords.single().third)
        }

    @Test
    fun `tapping a word looks it up with its sentence and the article entry`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()

            viewModel.onWordClick("Workers", "Workers rest.")
            assertTrue(
                viewModel.uiState.value.lookup!!
                    .isLoading,
            )
            runCurrent()

            val lookup = viewModel.uiState.value.lookup!!
            assertEquals("Workers" to "Workers rest.", repository.lookups.single())
            assertFalse(lookup.isLoading)
            assertEquals("công nhân", lookup.result?.meaningVi)
            assertEquals("workers", lookup.vocabulary?.word)

            viewModel.onLookupDismiss()
            assertNull(viewModel.uiState.value.lookup)
        }

    @Test
    fun `failed lookup can be retried`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.lookup = AppResult.Failure(AppError.Network)
            val viewModel = started()

            viewModel.onWordClick("rest", "Workers rest.")
            runCurrent()
            assertEquals(
                AppError.Network,
                viewModel.uiState.value.lookup
                    ?.error,
            )

            repository.lookup = AppResult.Success(RestLookup)
            viewModel.onLookupRetry()
            runCurrent()
            assertNull(
                viewModel.uiState.value.lookup
                    ?.error,
            )
            assertNotNull(
                viewModel.uiState.value.lookup
                    ?.result,
            )
            assertEquals(2, repository.lookups.size)
        }

    @Test
    fun `unknown article shows the error and nothing to read`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.article =
                AppResult.Failure(AppError.Server(code = "NEWS_ARTICLE_NOT_FOUND", status = 404))
            val viewModel = started()

            val state = viewModel.uiState.value
            assertNull(state.article)
            assertEquals(404, (state.error as AppError.Server).status)

            viewModel.onReachedEnd()
            runCurrent()
            assertFalse(viewModel.uiState.value.done)
        }

    private companion object {
        val RestLookup =
            WordLookup(
                text = "rest",
                headword = "rest",
                phonetic = null,
                partOfSpeech = null,
                meaningVi = "nghỉ ngơi",
                definitionEn = null,
                example = null,
                exampleVi = null,
            )
    }

    @Test
    fun `a new look is kept on this device and only size and background reach the server`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started(signedIn = true)
            val modern = ReaderLook(style = ReaderStyle.MODERN)

            viewModel.onLookChange(modern)
            runCurrent()
            assertEquals(modern, repository.localMode?.look)
            assertTrue(repository.stateUpdates.isEmpty())

            viewModel.onLookChange(modern.copy(isDark = true, fontSize = 20))
            runCurrent()
            val saved = repository.stateUpdates.last().second
            assertEquals(true, saved?.dark)
            assertEquals(20, saved?.fontSize)
        }

    @Test
    fun `a known word is saved and taken back when saving fails`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started(signedIn = true)

            viewModel.onToggleKnown("workers")
            runCurrent()
            assertEquals(setOf("workers"), repository.savedKnownWords.last())

            repository.stateFailure = AppError.Network
            viewModel.onToggleKnown("workers")
            runCurrent()
            assertEquals(setOf("workers"), viewModel.uiState.value.knownWords)
        }

    @Test
    fun `saving a looked-up word marks it saved`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started(signedIn = true)
            viewModel.onWordClick("workers", "Workers rest.")
            runCurrent()

            viewModel.onSaveWord()
            runCurrent()

            assertEquals(
                WordSaveState.SAVED,
                viewModel.uiState.value.lookup
                    ?.save,
            )
        }
}

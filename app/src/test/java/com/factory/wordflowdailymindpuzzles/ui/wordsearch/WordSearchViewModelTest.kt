package com.factory.wordflowdailymindpuzzles.ui.wordsearch

import app.cash.turbine.test
import com.factory.wordflowdailymindpuzzles.data.GameRepository
import com.factory.wordflowdailymindpuzzles.data.WordBank
import com.factory.wordflowdailymindpuzzles.data.WordSearchResult
import com.factory.wordflowdailymindpuzzles.data.billing.PremiumManager
import com.factory.wordflowdailymindpuzzles.domain.GridCell
import com.factory.wordflowdailymindpuzzles.domain.PlacedWord
import com.factory.wordflowdailymindpuzzles.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class WordSearchViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: GameRepository = mockk(relaxed = true)
    private val premiumManager: PremiumManager = mockk(relaxed = true)
    private val results = MutableStateFlow<List<WordSearchResult>>(emptyList())

    @Before
    fun setUp() {
        coEvery { repository.saveWordSearchResult(any()) } returns Unit
        every { repository.observeWordSearchResults() } returns results
    }

    private fun result(category: String, timeMs: Long, completed: Boolean = true) = WordSearchResult(
        date = "2026-01-01", category = category, wordsFound = 6, totalWords = 6,
        timeTakenMs = timeMs, completed = completed
    )

    private fun createViewModel(isPremium: Boolean = false): WordSearchViewModel {
        every { premiumManager.isPremium } returns MutableStateFlow(isPremium)
        val viewModel = WordSearchViewModel(repository, premiumManager)
        mainDispatcherRule.testDispatcher.scheduler.runCurrent()
        return viewModel
    }

    private fun completeWord(viewModel: WordSearchViewModel, placed: PlacedWord) {
        viewModel.onDragStart(placed.cells.first())
        viewModel.onDrag(placed.cells.last())
        viewModel.onDragEnd()
    }

    @Test
    fun `loads a puzzle for the free category on start`() {
        val viewModel = createViewModel()

        val state = viewModel.uiState.value
        assertEquals(FREE_WORD_SEARCH_CATEGORY, state.category)
        assertTrue(state.puzzle != null)
        assertTrue(state.foundWords.isEmpty())
        assertFalse(state.isCompleted)
    }

    @Test
    fun `two view models on the same day show the identical daily grid`() {
        val first = createViewModel().uiState.value
        val second = createViewModel().uiState.value

        assertTrue(first.isDaily)
        assertTrue(second.isDaily)
        assertEquals(FREE_WORD_SEARCH_CATEGORY, first.category)
        assertEquals(first.puzzle!!.letters, second.puzzle!!.letters)
        assertEquals(first.puzzle!!.placedWords, second.puzzle!!.placedWords)
    }

    @Test
    fun `new puzzle after the daily grid produces a different random grid`() {
        val viewModel = createViewModel()
        val daily = viewModel.uiState.value.puzzle!!

        viewModel.startNewPuzzle(FREE_WORD_SEARCH_CATEGORY)

        val state = viewModel.uiState.value
        assertFalse(state.isDaily)
        assertNotEquals(daily.letters, state.puzzle!!.letters)
    }

    @Test
    fun `starting a locked category without premium requests the paywall and keeps the puzzle`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel(isPremium = false)
            val lockedCategory = WordBank.wordSearchCategories.keys.first { it != FREE_WORD_SEARCH_CATEGORY }
            val stateBefore = viewModel.uiState.value

            viewModel.paywallRequests.test {
                viewModel.startNewPuzzle(lockedCategory)
                awaitItem()
            }

            assertEquals(stateBefore, viewModel.uiState.value)
        }

    @Test
    fun `starting a locked category with premium loads that category's puzzle`() {
        val viewModel = createViewModel(isPremium = true)
        val unlockedCategory = WordBank.wordSearchCategories.keys.first { it != FREE_WORD_SEARCH_CATEGORY }

        viewModel.startNewPuzzle(unlockedCategory)

        val state = viewModel.uiState.value
        assertEquals(unlockedCategory, state.category)
        assertTrue(state.foundWords.isEmpty())
        assertFalse(state.isCompleted)
    }

    @Test
    fun `dragging along a placed word marks it found`() {
        val viewModel = createViewModel()
        val puzzle = viewModel.uiState.value.puzzle!!
        val word = puzzle.placedWords.first()

        completeWord(viewModel, word)

        val state = viewModel.uiState.value
        assertTrue(state.foundWords.contains(word.word))
        assertTrue(state.selection.isEmpty())
    }

    @Test
    fun `dragging a selection that matches no word clears the selection`() {
        val viewModel = createViewModel()
        val puzzle = viewModel.uiState.value.puzzle!!
        val corner = puzzle.placedWords.flatMap { it.cells }.toSet()
        val emptyCell = (0 until puzzle.size).flatMap { r -> (0 until puzzle.size).map { c -> com.factory.wordflowdailymindpuzzles.domain.GridCell(r, c) } }
            .first { it !in corner }

        viewModel.onDragStart(emptyCell)
        viewModel.onDrag(emptyCell)
        viewModel.onDragEnd()

        assertTrue(viewModel.uiState.value.foundWords.isEmpty())
        assertTrue(viewModel.uiState.value.selection.isEmpty())
    }

    @Test
    fun `tapping a word's first then last letter marks it found`() {
        val viewModel = createViewModel()
        val word = viewModel.uiState.value.puzzle!!.placedWords.first()

        viewModel.onCellTap(word.cells.first())
        assertEquals(listOf(word.cells.first()), viewModel.uiState.value.selection)
        viewModel.onCellTap(word.cells.last())

        val state = viewModel.uiState.value
        assertTrue(state.foundWords.contains(word.word))
        assertTrue(state.selection.isEmpty())
    }

    @Test
    fun `tapping two cells that form no placed word clears the selection`() {
        val viewModel = createViewModel()
        val puzzle = viewModel.uiState.value.puzzle!!
        val wordCells = puzzle.placedWords.flatMap { it.cells }.toSet()
        val allCells = (0 until puzzle.size).flatMap { r -> (0 until puzzle.size).map { c -> GridCell(r, c) } }
        // The selected line always contains the anchor, so anchoring on a non-word cell can never match.
        val anchor = allCells.first { it !in wordCells }
        val other = allCells.first { it != anchor }

        viewModel.onCellTap(anchor)
        viewModel.onCellTap(other)

        assertTrue(viewModel.uiState.value.foundWords.isEmpty())
        assertTrue(viewModel.uiState.value.selection.isEmpty())
    }

    @Test
    fun `tapping the anchor cell again cancels the pending selection`() {
        val viewModel = createViewModel()
        val word = viewModel.uiState.value.puzzle!!.placedWords.first()

        viewModel.onCellTap(word.cells.first())
        viewModel.onCellTap(word.cells.first())
        assertTrue(viewModel.uiState.value.selection.isEmpty())

        // Anchor was cleared: the next tap starts a fresh selection instead of completing a line.
        viewModel.onCellTap(word.cells.last())
        assertEquals(listOf(word.cells.last()), viewModel.uiState.value.selection)
        assertTrue(viewModel.uiState.value.foundWords.isEmpty())
    }

    @Test
    fun `finding every word completes the puzzle and persists the result`() {
        val viewModel = createViewModel()
        val puzzle = viewModel.uiState.value.puzzle!!

        puzzle.placedWords.forEach { completeWord(viewModel, it) }
        mainDispatcherRule.testDispatcher.scheduler.runCurrent()

        val state = viewModel.uiState.value
        assertTrue(state.isCompleted)
        assertEquals(puzzle.placedWords.size, state.foundWords.size)
        coVerify(exactly = 1) {
            repository.saveWordSearchResult(match {
                it.completed && it.wordsFound == puzzle.placedWords.size && it.totalWords == puzzle.placedWords.size
            })
        }
    }

    @Test
    fun `best time is the lowest completed time in the current category`() {
        val other = WordBank.wordSearchCategories.keys.first { it != FREE_WORD_SEARCH_CATEGORY }
        results.value = listOf(
            result(FREE_WORD_SEARCH_CATEGORY, 95_000),
            result(FREE_WORD_SEARCH_CATEGORY, 42_400),
            result(FREE_WORD_SEARCH_CATEGORY, 10_000, completed = false),
            result(other, 5_000)
        )

        val viewModel = createViewModel()

        assertEquals(42, viewModel.uiState.value.bestSeconds)
    }

    @Test
    fun `best time is hidden when the category has no completions`() {
        val viewModel = createViewModel()

        assertNull(viewModel.uiState.value.bestSeconds)
    }

    @Test
    fun `switching category updates the best time`() {
        val other = WordBank.wordSearchCategories.keys.first { it != FREE_WORD_SEARCH_CATEGORY }
        results.value = listOf(result(FREE_WORD_SEARCH_CATEGORY, 60_000), result(other, 30_000))
        val viewModel = createViewModel(isPremium = true)
        assertEquals(60, viewModel.uiState.value.bestSeconds)

        viewModel.startNewPuzzle(other)

        assertEquals(30, viewModel.uiState.value.bestSeconds)
    }

    @Test
    fun `finishing faster than the previous best flags a new best`() {
        results.value = listOf(result(FREE_WORD_SEARCH_CATEGORY, 60_000))
        val viewModel = createViewModel()

        viewModel.uiState.value.puzzle!!.placedWords.forEach { completeWord(viewModel, it) }

        assertTrue(viewModel.uiState.value.isCompleted)
        assertTrue(viewModel.uiState.value.isNewBest)
    }

    @Test
    fun `using a hint highlights the first cell of an unfound word`() {
        val viewModel = createViewModel()
        val words = viewModel.uiState.value.puzzle!!.placedWords
        completeWord(viewModel, words.first())

        viewModel.useHint()

        val state = viewModel.uiState.value
        val target = words.first { it.word !in state.foundWords }
        assertEquals(target.cells.first(), state.hintCell)
        assertEquals(1, state.hintsUsed)
    }

    @Test
    fun `finding the hinted word clears the hint`() {
        val viewModel = createViewModel()
        viewModel.useHint()
        val target = viewModel.uiState.value.puzzle!!.placedWords.first()
        assertEquals(target.cells.first(), viewModel.uiState.value.hintCell)

        completeWord(viewModel, target)

        assertNull(viewModel.uiState.value.hintCell)
    }

    @Test
    fun `starting a new puzzle clears the hint`() {
        val viewModel = createViewModel()
        viewModel.useHint()

        viewModel.startNewPuzzle(FREE_WORD_SEARCH_CATEGORY)

        assertNull(viewModel.uiState.value.hintCell)
        assertEquals(0, viewModel.uiState.value.hintsUsed)
    }

    @Test
    fun `hint does nothing once the puzzle is completed`() {
        val viewModel = createViewModel()
        viewModel.uiState.value.puzzle!!.placedWords.forEach { completeWord(viewModel, it) }

        viewModel.useHint()

        assertNull(viewModel.uiState.value.hintCell)
        assertEquals(0, viewModel.uiState.value.hintsUsed)
    }

    @Test
    fun `finishing faster with a hint does not flag a new best`() {
        results.value = listOf(result(FREE_WORD_SEARCH_CATEGORY, 60_000))
        val viewModel = createViewModel()
        viewModel.useHint()

        viewModel.uiState.value.puzzle!!.placedWords.forEach { completeWord(viewModel, it) }

        assertTrue(viewModel.uiState.value.isCompleted)
        assertFalse(viewModel.uiState.value.isNewBest)
    }

    @Test
    fun `finishing without beating the previous best does not flag a new best`() {
        results.value = listOf(result(FREE_WORD_SEARCH_CATEGORY, 0))
        val viewModel = createViewModel()

        viewModel.uiState.value.puzzle!!.placedWords.forEach { completeWord(viewModel, it) }

        assertTrue(viewModel.uiState.value.isCompleted)
        assertFalse(viewModel.uiState.value.isNewBest)
    }
}

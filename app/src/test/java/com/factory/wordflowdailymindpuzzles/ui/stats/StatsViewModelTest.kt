package com.factory.wordflowdailymindpuzzles.ui.stats

import app.cash.turbine.test
import com.factory.wordflowdailymindpuzzles.data.DailyPuzzleResult
import com.factory.wordflowdailymindpuzzles.data.GameRepository
import com.factory.wordflowdailymindpuzzles.data.WordSearchResult
import com.factory.wordflowdailymindpuzzles.data.billing.PremiumManager
import com.factory.wordflowdailymindpuzzles.testutil.MainDispatcherRule
import com.factory.wordflowdailymindpuzzles.util.DateUtils
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class StatsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: GameRepository = mockk()
    private val premiumManager: PremiumManager = mockk()
    private val isPremiumFlow = MutableStateFlow(false)

    private fun dailyResult(date: String, solved: Boolean, attempts: Int = 1) = DailyPuzzleResult(
        date = date, word = "APPLE", solved = solved, attempts = attempts, hintsUsed = 0, timeTakenMs = 1000L
    )

    private fun wordSearchResult(completed: Boolean) = WordSearchResult(
        date = "2026-01-01", category = "Animals", wordsFound = 8, totalWords = 8,
        timeTakenMs = 4000L, completed = completed
    )

    private fun createViewModel(
        dailyResults: List<DailyPuzzleResult> = emptyList(),
        wordSearchResults: List<WordSearchResult> = emptyList()
    ): StatsViewModel {
        every { repository.observeDailyResults() } returns flowOf(dailyResults)
        every { repository.observeWordSearchResults() } returns flowOf(wordSearchResults)
        every { premiumManager.isPremium } returns isPremiumFlow
        return StatsViewModel(repository, premiumManager)
    }

    @Test
    fun `initial state is default when there is no history`() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertEquals(StatsUiState(), awaitItem())
        }
    }

    @Test
    fun `state aggregates streaks, totals and premium flag`() = runTest(mainDispatcherRule.testDispatcher) {
        val today = DateUtils.todayKey()
        val dailyResults = listOf(dailyResult(today, solved = true), dailyResult("2020-01-01", solved = false))
        val wordSearchResults = listOf(wordSearchResult(completed = true), wordSearchResult(completed = false))
        isPremiumFlow.value = true

        val viewModel = createViewModel(dailyResults, wordSearchResults)

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(1, state.currentStreak)
            assertEquals(1, state.longestStreak)
            assertEquals(1, state.totalScrambleSolved)
            assertEquals(1, state.totalWordSearchCompleted)
            assertEquals(dailyResults, state.recentResults)
            assertEquals(true, state.isPremium)
        }
    }

    @Test
    fun `recentResults is capped at 30 entries`() = runTest(mainDispatcherRule.testDispatcher) {
        val dailyResults = (1..40).map { dailyResult("2026-01-%02d".format(it % 28 + 1), solved = true) }

        val viewModel = createViewModel(dailyResults)

        viewModel.uiState.test {
            assertEquals(30, awaitItem().recentResults.size)
        }
    }

    @Test
    fun `state updates when premium status changes`() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertEquals(false, awaitItem().isPremium)
            isPremiumFlow.value = true
            assertEquals(true, awaitItem().isPremium)
        }
    }

    @Test
    fun `win rate and average attempts are computed from daily results`() = runTest(mainDispatcherRule.testDispatcher) {
        val dailyResults = listOf(
            dailyResult("2026-01-04", solved = true, attempts = 1),
            dailyResult("2026-01-03", solved = true, attempts = 2),
            dailyResult("2026-01-02", solved = true, attempts = 2),
            dailyResult("2026-01-01", solved = false, attempts = 9)
        )

        val viewModel = createViewModel(dailyResults)

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(75, state.winRatePercent)
            assertEquals(5.0 / 3, state.averageAttempts!!, 1e-9)
        }
    }

    @Test
    fun `win rate and average attempts are null with no results`() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            val state = awaitItem()
            assertNull(state.winRatePercent)
            assertNull(state.averageAttempts)
        }
    }

    @Test
    fun `average attempts is null when every result was given up`() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = createViewModel(listOf(dailyResult("2026-01-01", solved = false, attempts = 3)))

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(0, state.winRatePercent)
            assertNull(state.averageAttempts)
        }
    }
}

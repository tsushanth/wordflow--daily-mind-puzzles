package com.factory.wordflowdailymindpuzzles.ui.home

import app.cash.turbine.test
import com.factory.wordflowdailymindpuzzles.data.DailyPuzzleResult
import com.factory.wordflowdailymindpuzzles.data.GameRepository
import com.factory.wordflowdailymindpuzzles.testutil.MainDispatcherRule
import com.factory.wordflowdailymindpuzzles.util.DateUtils
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: GameRepository = mockk()

    private fun result(date: String, solved: Boolean) = DailyPuzzleResult(
        date = date,
        word = "APPLE",
        solved = solved,
        attempts = 1,
        hintsUsed = 0,
        timeTakenMs = 1000L
    )

    @Test
    fun `initial state is default when no results exist`() = runTest(mainDispatcherRule.testDispatcher) {
        every { repository.observeDailyResults() } returns flowOf(emptyList())
        val viewModel = HomeViewModel(repository)

        viewModel.uiState.test {
            assertEquals(HomeUiState(), awaitItem())
        }
    }

    @Test
    fun `state reflects streaks and totals from solved results`() = runTest(mainDispatcherRule.testDispatcher) {
        val today = DateUtils.todayKey()
        val yesterday = java.time.LocalDate.now().minusDays(1).toString()
        val results = listOf(
            result(today, solved = true),
            result(yesterday, solved = true),
            result("2020-01-01", solved = false)
        )
        every { repository.observeDailyResults() } returns flowOf(results)

        val viewModel = HomeViewModel(repository)

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(2, state.currentStreak)
            assertEquals(2, state.longestStreak)
            assertEquals(true, state.solvedToday)
            assertEquals(2, state.totalSolved)
        }
    }

    @Test
    fun `solvedToday is false when today's puzzle is unsolved`() = runTest(mainDispatcherRule.testDispatcher) {
        val today = DateUtils.todayKey()
        every { repository.observeDailyResults() } returns flowOf(listOf(result(today, solved = false)))

        val viewModel = HomeViewModel(repository)

        viewModel.uiState.test {
            assertEquals(false, awaitItem().solvedToday)
        }
    }

    @Test
    fun `playedToday is true when today's puzzle was given up`() = runTest(mainDispatcherRule.testDispatcher) {
        val today = DateUtils.todayKey()
        every { repository.observeDailyResults() } returns flowOf(listOf(result(today, solved = false)))

        val viewModel = HomeViewModel(repository)

        viewModel.uiState.test {
            // stateIn starts with the default state; wait for the mapped state derived from the repository flow.
            var state = awaitItem()
            if (state == HomeUiState()) state = awaitItem()
            assertEquals(true, state.playedToday)
            assertEquals(false, state.solvedToday)
        }
    }

    @Test
    fun `playedToday is false when there is no result for today`() = runTest(mainDispatcherRule.testDispatcher) {
        every { repository.observeDailyResults() } returns flowOf(listOf(result("2020-01-01", solved = true)))

        val viewModel = HomeViewModel(repository)

        viewModel.uiState.test {
            var state = awaitItem()
            if (state == HomeUiState()) state = awaitItem()
            assertEquals(1, state.totalSolved)
            assertEquals(false, state.playedToday)
        }
    }

    private suspend fun mappedState(viewModel: HomeViewModel): HomeUiState {
        var state: HomeUiState = HomeUiState()
        viewModel.uiState.test {
            state = awaitItem()
            if (state == HomeUiState()) state = awaitItem()
        }
        return state
    }

    @Test
    fun `streak is at risk when yesterday was solved and today is unplayed`() = runTest(mainDispatcherRule.testDispatcher) {
        val yesterday = java.time.LocalDate.now().minusDays(1).toString()
        val dayBefore = java.time.LocalDate.now().minusDays(2).toString()
        every { repository.observeDailyResults() } returns
            flowOf(listOf(result(yesterday, solved = true), result(dayBefore, solved = true)))

        val state = mappedState(HomeViewModel(repository))

        assertEquals(2, state.currentStreak)
        assertEquals(true, state.streakAtRisk)
    }

    @Test
    fun `streak is not at risk once today is played`() = runTest(mainDispatcherRule.testDispatcher) {
        val today = DateUtils.todayKey()
        val yesterday = java.time.LocalDate.now().minusDays(1).toString()
        every { repository.observeDailyResults() } returns
            flowOf(listOf(result(today, solved = true), result(yesterday, solved = true)))

        val state = mappedState(HomeViewModel(repository))

        assertEquals(2, state.currentStreak)
        assertEquals(false, state.streakAtRisk)
    }

    @Test
    fun `streak is not at risk when there is no current streak`() = runTest(mainDispatcherRule.testDispatcher) {
        every { repository.observeDailyResults() } returns flowOf(listOf(result("2020-01-01", solved = true)))

        val state = mappedState(HomeViewModel(repository))

        assertEquals(0, state.currentStreak)
        assertEquals(1, state.totalSolved)
        assertEquals(false, state.streakAtRisk)
    }

    @Test
    fun `state updates as the underlying flow emits new results`() = runTest(mainDispatcherRule.testDispatcher) {
        val today = DateUtils.todayKey()
        every { repository.observeDailyResults() } returns kotlinx.coroutines.flow.flow {
            emit(emptyList())
            emit(listOf(result(today, solved = true)))
        }

        val viewModel = HomeViewModel(repository)

        viewModel.uiState.test {
            assertEquals(0, awaitItem().totalSolved)
            assertEquals(1, awaitItem().totalSolved)
        }
    }
}

package com.factory.wordflowdailymindpuzzles.ui.wordsearch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.factory.wordflowdailymindpuzzles.data.GameRepository
import com.factory.wordflowdailymindpuzzles.data.WordBank
import com.factory.wordflowdailymindpuzzles.data.WordSearchResult
import com.factory.wordflowdailymindpuzzles.data.billing.PremiumManager
import com.factory.wordflowdailymindpuzzles.domain.GridCell
import com.factory.wordflowdailymindpuzzles.domain.WordSearchEngine
import com.factory.wordflowdailymindpuzzles.domain.WordSearchPuzzle
import com.factory.wordflowdailymindpuzzles.util.DateUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Only the first category is free to play; the rest require Premium. */
val FREE_WORD_SEARCH_CATEGORY: String = WordBank.wordSearchCategories.keys.first()

data class WordSearchUiState(
    val category: String = FREE_WORD_SEARCH_CATEGORY,
    val puzzle: WordSearchPuzzle? = null,
    val foundWords: Set<String> = emptySet(),
    val selection: List<GridCell> = emptyList(),
    val elapsedSeconds: Int = 0,
    val isCompleted: Boolean = false,
    /** True while today's shared daily grid (free category, date-seeded) is shown. */
    val isDaily: Boolean = false,
    /** Fastest past completion in [category], in seconds; null when there is none yet. */
    val bestSeconds: Int? = null,
    /** True once the just-finished puzzle beat the previous best for its category. */
    val isNewBest: Boolean = false,
    /** First cell of an unfound word revealed by a hint; null when no hint is showing. */
    val hintCell: GridCell? = null,
    /** Hints used on the current puzzle. A run with hints never counts as a new best. */
    val hintsUsed: Int = 0
)

class WordSearchViewModel(
    private val repository: GameRepository,
    private val premiumManager: PremiumManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(WordSearchUiState())
    val uiState: StateFlow<WordSearchUiState> = _uiState.asStateFlow()

    val isPremium: StateFlow<Boolean> = premiumManager.isPremium

    private val _paywallRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val paywallRequests: SharedFlow<Unit> = _paywallRequests.asSharedFlow()

    private var timerJob: Job? = null
    private var dragStart: GridCell? = null
    private var tapAnchor: GridCell? = null
    private var bestMsByCategory: Map<String, Long> = emptyMap()

    init {
        viewModelScope.launch {
            repository.observeWordSearchResults().collect { results ->
                bestMsByCategory = results.filter { it.completed }
                    .groupBy { it.category }
                    .mapValues { (_, list) -> list.minOf { it.timeTakenMs } }
                _uiState.value = _uiState.value.copy(bestSeconds = bestSecondsFor(_uiState.value.category))
            }
        }
        startDailyPuzzle()
    }

    private fun bestSecondsFor(category: String): Int? =
        bestMsByCategory[category]?.let { (it / 1000).toInt() }

    /** Today's daily grid: free category, seeded by the date so every player gets the same grid all day. */
    fun startDailyPuzzle() {
        val words = WordBank.wordSearchCategories.getValue(FREE_WORD_SEARCH_CATEGORY)
        val puzzle = WordSearchEngine.generate(words, size = 10, seed = DateUtils.todayEpochDay())
        timerJob?.cancel()
        _uiState.value = WordSearchUiState(
            category = FREE_WORD_SEARCH_CATEGORY,
            puzzle = puzzle,
            isDaily = true,
            bestSeconds = bestSecondsFor(FREE_WORD_SEARCH_CATEGORY)
        )
        startTimer()
    }

    fun startNewPuzzle(category: String) {
        if (category != FREE_WORD_SEARCH_CATEGORY && !premiumManager.isPremium.value) {
            _paywallRequests.tryEmit(Unit)
            return
        }
        val words = WordBank.wordSearchCategories.getValue(category)
        val puzzle = WordSearchEngine.generate(words, size = 10)
        timerJob?.cancel()
        tapAnchor = null
        _uiState.value = WordSearchUiState(category = category, puzzle = puzzle, bestSeconds = bestSecondsFor(category))
        startTimer()
    }

    private fun startTimer() {
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                if (_uiState.value.isCompleted) break
                _uiState.value = _uiState.value.copy(elapsedSeconds = _uiState.value.elapsedSeconds + 1)
            }
        }
    }

    /** Highlights the first cell of the first word that has not been found yet. Hints are free. */
    fun useHint() {
        val state = _uiState.value
        if (state.isCompleted) return
        val puzzle = state.puzzle ?: return
        val target = puzzle.placedWords.firstOrNull { it.word !in state.foundWords } ?: return
        _uiState.value = state.copy(hintCell = target.cells.first(), hintsUsed = state.hintsUsed + 1)
    }

    fun onDragStart(cell: GridCell) {
        if (_uiState.value.isCompleted) return
        tapAnchor = null
        dragStart = cell
        _uiState.value = _uiState.value.copy(selection = listOf(cell))
    }

    /**
     * Tap-to-select alternative to dragging: the first tap anchors a cell, the second tap
     * selects the line from the anchor to that cell and checks it. Tapping the anchor again cancels.
     */
    fun onCellTap(cell: GridCell) {
        if (_uiState.value.isCompleted) return
        val anchor = tapAnchor
        if (anchor == null) {
            tapAnchor = cell
            _uiState.value = _uiState.value.copy(selection = listOf(cell))
            return
        }
        tapAnchor = null
        if (anchor == cell) {
            _uiState.value = _uiState.value.copy(selection = emptyList())
            return
        }
        dragStart = anchor
        onDrag(cell)
        onDragEnd()
    }

    fun onDrag(cell: GridCell) {
        val start = dragStart ?: return
        val puzzle = _uiState.value.puzzle ?: return
        val snapped = WordSearchEngine.snapToLine(start, cell, puzzle.size)
        val line = WordSearchEngine.cellsAlongLine(start, snapped)
        _uiState.value = _uiState.value.copy(selection = line)
    }

    fun onDragEnd() {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        val selectedSet = state.selection.toSet()

        val match = puzzle.placedWords.firstOrNull { placed ->
            !state.foundWords.contains(placed.word) && placed.cells.toSet() == selectedSet
        }

        if (match != null) {
            val newFound = state.foundWords + match.word
            val allFound = newFound.size == puzzle.placedWords.size
            _uiState.value = state.copy(
                foundWords = newFound,
                selection = emptyList(),
                isCompleted = allFound,
                isNewBest = allFound && state.hintsUsed == 0 &&
                    state.bestSeconds != null && state.elapsedSeconds < state.bestSeconds,
                // Finding the word that starts at the hinted cell clears the hint.
                hintCell = state.hintCell?.takeIf { it != match.cells.first() }
            )
            if (allFound) {
                timerJob?.cancel()
                persistCompletion(
                    elapsedMs = state.elapsedSeconds * 1000L,
                    wordsFound = newFound.size,
                    total = puzzle.placedWords.size
                )
            }
        } else {
            _uiState.value = state.copy(selection = emptyList())
        }
        dragStart = null
    }

    private fun persistCompletion(elapsedMs: Long, wordsFound: Int, total: Int) {
        viewModelScope.launch {
            repository.saveWordSearchResult(
                WordSearchResult(
                    date = DateUtils.todayKey(),
                    category = _uiState.value.category,
                    wordsFound = wordsFound,
                    totalWords = total,
                    timeTakenMs = elapsedMs,
                    completed = true
                )
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}

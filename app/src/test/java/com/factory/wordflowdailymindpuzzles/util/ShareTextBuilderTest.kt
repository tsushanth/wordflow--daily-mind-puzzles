package com.factory.wordflowdailymindpuzzles.util

import com.factory.wordflowdailymindpuzzles.data.WordBank
import com.factory.wordflowdailymindpuzzles.domain.WordSearchEngine
import com.factory.wordflowdailymindpuzzles.ui.wordsearch.FREE_WORD_SEARCH_CATEGORY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ShareTextBuilderTest {

    @Test
    fun `solved result includes tries hints and time`() {
        assertEquals(
            "WordFlow Daily Scramble 2026-12-07: solved in 2 tries, 1 hint, 45s",
            ShareTextBuilder.build("2026-12-07", solved = true, attempts = 2, hintsUsed = 1, seconds = 45)
        )
    }

    @Test
    fun `gave up result is reported as such`() {
        assertEquals(
            "WordFlow Daily Scramble 2026-12-07: gave up after 1 try, 0 hints, 30s",
            ShareTextBuilder.build("2026-12-07", solved = false, attempts = 1, hintsUsed = 0, seconds = 30)
        )
    }

    @Test
    fun `unknown elapsed time is left out`() {
        assertEquals(
            "WordFlow Daily Scramble 2026-12-07: solved in 1 try, 2 hints",
            ShareTextBuilder.build("2026-12-07", solved = true, attempts = 1, hintsUsed = 2, seconds = null)
        )
    }

    @Test
    fun `word search result includes date words found and time`() {
        assertEquals(
            "WordFlow Daily Word Search 2026-12-07: 8/8 words in 95s",
            ShareTextBuilder.buildWordSearch("2026-12-07", wordsFound = 8, totalWords = 8, seconds = 95)
        )
    }

    @Test
    fun `word search share text contains no puzzle words`() {
        val words = WordBank.wordSearchCategories.getValue(FREE_WORD_SEARCH_CATEGORY)
        val puzzle = WordSearchEngine.generate(words, size = 10, seed = 20_000L)
        val text = ShareTextBuilder.buildWordSearch(
            "2026-12-07",
            wordsFound = puzzle.placedWords.size,
            totalWords = puzzle.placedWords.size,
            seconds = 95
        )
        puzzle.placedWords.forEach { placed ->
            assertFalse(placed.word, text.uppercase().contains(placed.word.uppercase()))
        }
    }
}

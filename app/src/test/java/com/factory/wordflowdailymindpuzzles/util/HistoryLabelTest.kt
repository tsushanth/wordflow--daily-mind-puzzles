package com.factory.wordflowdailymindpuzzles.util

import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryLabelTest {

    @Test
    fun `singular forms`() {
        assertEquals("1 try, 1 hint", HistoryLabel.triesAndHints(1, 1))
    }

    @Test
    fun `plural forms`() {
        assertEquals("3 tries, 2 hints", HistoryLabel.triesAndHints(3, 2))
    }

    @Test
    fun `zero uses plural`() {
        assertEquals("0 tries, 0 hints", HistoryLabel.triesAndHints(0, 0))
    }

    @Test
    fun `mixed singular and plural`() {
        assertEquals("2 tries, 1 hint", HistoryLabel.triesAndHints(2, 1))
        assertEquals("1 try, 0 hints", HistoryLabel.triesAndHints(1, 0))
    }
}

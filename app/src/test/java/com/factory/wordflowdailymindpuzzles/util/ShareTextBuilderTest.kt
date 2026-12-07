package com.factory.wordflowdailymindpuzzles.util

import org.junit.Assert.assertEquals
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
}

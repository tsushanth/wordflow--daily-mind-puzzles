package com.factory.wordflowdailymindpuzzles.util

/** Formats the tries/hints summary shown on Recent History rows. */
object HistoryLabel {
    fun triesAndHints(attempts: Int, hintsUsed: Int): String {
        val tries = if (attempts == 1) "1 try" else "$attempts tries"
        val hints = if (hintsUsed == 1) "1 hint" else "$hintsUsed hints"
        return "$tries, $hints"
    }
}

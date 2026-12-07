package com.factory.wordflowdailymindpuzzles.util

/** Builds spoiler-free share text for a Daily Scramble result. Never includes the target word. */
object ShareTextBuilder {

    /** [seconds] is null when the elapsed time is unknown (e.g. a result loaded on an already-played day). */
    fun build(dateKey: String, solved: Boolean, attempts: Int, hintsUsed: Int, seconds: Int?): String {
        val outcome = if (solved) {
            "solved in $attempts ${if (attempts == 1) "try" else "tries"}"
        } else {
            "gave up after $attempts ${if (attempts == 1) "try" else "tries"}"
        }
        val hints = "$hintsUsed ${if (hintsUsed == 1) "hint" else "hints"}"
        val parts = listOfNotNull(outcome, hints, seconds?.let { "${it}s" })
        return "WordFlow Daily Scramble $dateKey: ${parts.joinToString(", ")}"
    }
}

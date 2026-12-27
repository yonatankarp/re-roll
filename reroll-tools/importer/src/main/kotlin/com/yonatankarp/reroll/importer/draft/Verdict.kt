package com.yonatankarp.reroll.importer.draft

/** What a review makes of an answer: it passes, it has a problem, or the review could not be read. */
sealed interface Verdict {
    data object Passed : Verdict

    data class Problem(val problem: String) : Verdict

    data object Unreadable : Verdict
}

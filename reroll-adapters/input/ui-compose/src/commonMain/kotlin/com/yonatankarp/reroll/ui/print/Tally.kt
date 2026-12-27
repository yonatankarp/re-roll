package com.yonatankarp.reroll.ui.print

/**
 * A wide box of rings for the player to fill in by hand as the game goes, under its [label]: each of its [counts] a
 * row of rings, as a printed sheet's death saves are.
 */
data class Tally(val label: String, val counts: List<Count>) {
    /** [rings] empty rings after their [label]. */
    data class Count(val label: String, val rings: Int)
}

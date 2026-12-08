package com.yonatankarp.reroll.dnd.grid.ground

/**
 * How far a creature can Long Jump, in feet: [running] after moving at least [runUp] feet on foot this move, and
 * [standing] without.
 */
data class LongJump(val standing: Int, val running: Int, val runUp: Int) {
    init {
        require(standing >= 0 && running >= 0 && runUp >= 0) { "A jump is no feet or more" }
    }
}

package com.yonatankarp.reroll.dnd.grid.ground

/** How much of a target is hidden from what comes at it, from none to all of it. [acBonus] is what it adds to AC. */
enum class Cover(val acBonus: Int) {
    None(0),
    Half(2),
    ThreeQuarters(5),

    /** Nothing can be aimed at the target at all, so there is no AC to add to. */
    Total(0),
}

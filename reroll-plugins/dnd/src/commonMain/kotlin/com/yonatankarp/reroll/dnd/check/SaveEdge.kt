package com.yonatankarp.reroll.dnd.check

import com.yonatankarp.reroll.dnd.creature.type.CreatureType

/**
 * How a saving throw goes worse for creatures of some [types], as a Construct's against Shatter: made with
 * Disadvantage, or failed without a roll, as its [roll] says.
 */
class SaveEdge(types: Set<CreatureType>, val roll: Roll) {
    val types: Set<CreatureType> = types.toSet()

    init {
        require(this.types.isNotEmpty()) { "A save goes worse for at least one type of creature" }
    }

    /** What becomes of the save's roll. */
    enum class Roll { Disadvantage, Fails }
}

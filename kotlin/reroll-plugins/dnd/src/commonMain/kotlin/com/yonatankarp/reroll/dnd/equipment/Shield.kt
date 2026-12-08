package com.yonatankarp.reroll.dnd.equipment

/** A shield, which adds [bonus] to the Armor Class of a creature trained with shields. */
class Shield(val bonus: Int) {
    init {
        require(bonus >= 1) { "A shield adds at least 1 to Armor Class, not $bonus" }
    }
}

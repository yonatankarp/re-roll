package com.yonatankarp.reroll.dnd.equipment

/**
 * A shield, which adds [bonus] to the Armor Class of a creature trained with shields. A magic shield's [plus], as a +1
 * Shield's, is part of its [bonus].
 */
class Shield(val bonus: Int, private val plus: Int = 0) {
    init {
        require(bonus >= 1) { "A shield adds at least 1 to Armor Class, not $bonus" }
        require(plus in 0..<bonus) { "A shield's magic bonus of $plus is part of the $bonus it adds" }
    }

    /** The same shield held without the attunement its magic needs: its plain bonus, with no [plus]. */
    fun unattuned(): Shield = Shield(bonus - plus)
}

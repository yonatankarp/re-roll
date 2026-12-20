package com.yonatankarp.reroll.dnd.action

import com.yonatankarp.reroll.dnd.damage.Damage

/**
 * An attack roll: its bonus to hit, the damage a hit deals, each part with its type, and how far it reaches. A stat
 * block prints all three; a character's comes from its weapon or spell.
 */
class Attack(val bonus: Int, damage: List<Damage>, val range: Range) {
    val damage: List<Damage> = damage.toList()

    init {
        require(this.damage.isNotEmpty()) { "An attack deals at least one kind of damage" }
    }

    /** The same attack dealing [damage] in place of its own. */
    fun dealing(damage: List<Damage>): Attack = Attack(bonus, damage, range)

    /**
     * How far an attack reaches: out to [feet], and with a long range past [normal] feet, where it has Disadvantage.
     * One that reaches 10 feet or less is a melee attack, any other a ranged one.
     */
    class Range(val feet: Int, val normal: Int?) {
        init {
            require(feet >= MELEE) { "An attack reaches at least $MELEE feet, not $feet" }
            require(normal == null || normal in MELEE until feet) {
                "A long range starts at $MELEE feet or more and short of the farthest reach, not at $normal of $feet"
            }
        }

        val isMelee: Boolean get() = feet <= REACH

        private companion object {
            const val MELEE = 5
            const val REACH = 10
        }
    }
}

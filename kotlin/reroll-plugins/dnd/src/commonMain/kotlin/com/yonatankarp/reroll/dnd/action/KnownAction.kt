package com.yonatankarp.reroll.dnd.action

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.content.ContentId

/** Something a creature knows how to do, how it is named among the creature's actions, and what it costs. */
class KnownAction internal constructor(val id: Id, val attack: Attack, val cost: Cost) {
    /**
     * What doing it spends: the turn's action, and for a levelled spell a spell slot too, or for a stat block's action
     * of limited use, as one that recharges or is used so many times a day, one of its uses.
     */
    enum class Cost { Action, ActionAndSpellSlot, ActionAndUse }

    /** Which of a creature's actions it is. */
    sealed interface Id {
        /** Whether it casts a spell rather than attacking with a weapon, a stat block's action or a bare hand. */
        val isSpell: Boolean
            get() = when (this) {
                is Cast -> true
                is Printed, is Wielded, is Thrown, UnarmedStrike -> false
            }

        /** The weapon it throws, if it is a throw. */
        val thrownWeapon: ContentId?
            get() = when (this) {
                is Thrown -> weapon
                is Printed, is Wielded, UnarmedStrike, is Cast -> null
            }

        /** The stat block's own action, by its place among the printed ones, the first being 0. */
        data class Printed(val index: Int) : Id {
            init {
                require(index >= 0) { "A printed action's place is 0 or more, not $index" }
            }
        }

        /** An attack with a weapon the creature has to hand, named by the weapon's content. */
        data class Wielded(val weapon: ContentId) : Id

        /** A throw of a weapon the creature has to hand. */
        data class Thrown(val weapon: ContentId) : Id

        /** The Unarmed Strike every creature can make. */
        data object UnarmedStrike : Id

        /** A spell the creature knows, cast. */
        data class Cast(val spell: Spell.Id) : Id
    }
}

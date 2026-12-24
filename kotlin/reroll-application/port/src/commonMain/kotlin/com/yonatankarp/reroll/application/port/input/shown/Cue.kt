package com.yonatankarp.reroll.application.port.input.shown

import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * A moment of a fight the board plays out as it happened, in the order it happened: a roll, a blow landing, a condition
 * gained, a fighter healed, down or risen again, an attack lost, the fight's start and end, a spell cast, the turn
 * passing, a step, a legendary creature's or its lair's doings, a save resisted. It changes nothing of the run; it is only how what happened is shown.
 * A moment that changes how a fighter stands carries how it stands after it, where the system shows it, so the board
 * can change each token as its moment plays.
 */
sealed interface Cue {
    /**
     * The die [roll] the fighter [by] rolled, at the fighter [at], none where it was rolled at no one, such as a save, and
     * the [attack] it was rolled for, none where it was no attack.
     */
    data class Rolled(val by: ActorId, val at: ActorId?, val roll: Roll, val attack: Attack? = null) : Cue {
        /** An attack, by the [name] of what it is made with, such as "Battleaxe", and its [style]. */
        data class Attack(val name: String, val style: Style) {
            /** How an attack is made: a weapon swung at one beside it, a shot or a throw, or a spell. */
            enum class Style {
                /** A blow struck at one within reach. */
                Melee,

                /** A shot or a throw from afar. */
                Ranged,

                /** A spell's attack. */
                Spell,
            }
        }
    }

    /**
     * The [fighter] took [amount] damage, in the system's words ([said]), a [critical] hit's or not, leaving it with the
     * share of its hit points [health], none where the system shows none, from the [dice] an attack rolled for it, such as
     * "1d8+3", none where the blow was no attack's or the system tells none.
     */
    data class Hurt(
        val fighter: ActorId,
        val amount: Int,
        val said: String,
        val critical: Boolean = false,
        val health: Float? = null,
        val dice: String? = null,
    ) : Cue {
        init {
            require(amount >= 0) { "Damage is taken in 0 points or more, not $amount" }
            require(health == null || health in 0f..1f) { "What is left of a fighter's hit points is a share from 0 to 1, not $health" }
        }
    }

    /** The [fighter] came under a [condition], such as "Prone", in the system's words ([said]). */
    data class Gained(val fighter: ActorId, val condition: String, val said: String) : Cue

    /**
     * The [fighter] regained [amount] hit points, in the system's words ([said]), leaving it with the share of its hit
     * points [health], none where the system shows none.
     */
    data class Healed(val fighter: ActorId, val amount: Int, val said: String, val health: Float? = null) : Cue {
        init {
            require(amount >= 0) { "Hit points are regained 0 or more at a time, not $amount" }
            require(health == null || health in 0f..1f) { "What is left of a fighter's hit points is a share from 0 to 1, not $health" }
        }
    }

    /**
     * The [fighter] rose again from none of its hit points, brought back, in the system's words ([said]), leaving it with
     * the share of its hit points [health], none where the system shows none.
     */
    data class Rose(val fighter: ActorId, val said: String, val health: Float? = null) : Cue {
        init {
            require(health == null || health in 0f..1f) { "What is left of a fighter's hit points is a share from 0 to 1, not $health" }
        }
    }

    /** The [fighter]'s attack was lost before it was made, as when its target fell first, in the system's words ([said]). */
    data class Lost(val fighter: ActorId, val said: String) : Cue

    /** The [fighter] went down, out of the fight, in the system's words ([said]). */
    data class Down(val fighter: ActorId, val said: String) : Cue

    /** The fight began, with one side [surprised], none where neither is. */
    data class Began(val surprised: Surprised? = null) : Cue

    /** The fight ended, as [outcome] says. */
    data class Ended(val outcome: Outcome) : Cue

    /** The [fighter] cast a spell, in the system's words ([said]), none where it gives none. */
    data class Cast(val fighter: ActorId, val said: String? = null) : Cue

    /** The turn passed to the [fighter]. */
    data class Turned(val fighter: ActorId) : Cue

    /**
     * The [fighter] stepped to the square [to], walking the [route], every square from the one it stood on to [to], none
     * where it went straight there, as a push, a fall or a leap.
     */
    data class Moved(val fighter: ActorId, val to: Combat.Square, val route: List<Combat.Square> = emptyList()) : Cue

    /** The [fighter], a legendary creature, took the legendary action [action], in the system's words ([said]). */
    data class Legendary(val fighter: ActorId, val action: String, val said: String) : Cue

    /** The [fighter] turned a failed save into a success by Legendary Resistance, with [left] uses left, in the system's words ([said]). */
    data class LegendaryResistance(val fighter: ActorId, val left: Int, val said: String) : Cue {
        init {
            require(left >= 0) { "Legendary Resistance has 0 uses left or more, not $left" }
        }
    }

    /** The lair took the lair action [action], in the system's words ([said]). */
    data class Lair(val action: String, val said: String) : Cue

    /** The [fighter] resisted [what], such as a spell, by its save, in the system's words ([said]). */
    data class Resisted(val fighter: ActorId, val what: String, val said: String) : Cue

    /** The side surprised as a fight begins. */
    enum class Surprised {
        /** The party is caught by surprise. */
        Party,

        /** The party catches its foes by surprise. */
        Foes,
    }

    /** How a fight came out. */
    enum class Outcome {
        /** Every foe is down. */
        Victory,

        /** The whole party is down. */
        Defeat,

        /** It is over with both sides standing, as when one fled. */
        Over,
    }
}

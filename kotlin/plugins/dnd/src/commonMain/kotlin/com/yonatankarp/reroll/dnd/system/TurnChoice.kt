package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/** What a creature can do when its turn comes, and the option that picks it. */
sealed interface TurnChoice {
    val option: Option

    /** End the turn, doing nothing more. */
    data object Pass : TurnChoice {
        override val option = Option(Option.Id("pass"), "End your turn")
    }

    /** Roll a Death Saving Throw, all a dying creature does on its turn. */
    data object DeathSave : TurnChoice {
        override val option = Option(Option.Id("deathSave"), "Roll a death saving throw")
    }

    /** Move, with [feetLeft] of this turn's movement still to spend. */
    data class Move(val feetLeft: Int) : TurnChoice {
        override val option get() = Option(Option.Id("move"), "Move ($feetLeft ft left)")
    }

    /** Make the attack [action] at [target], which [looks] as it does to the one choosing. */
    data class Use(val action: KnownAction.Id, val target: ActorId, val looks: Looks) : TurnChoice {
        override val option
            get() = Option(Option.Id("${action.key}|${target.value}"), "${action.key}: ${target.value} (${looks.text})")

        /** What a choice of target says of its health: a party member's Hit Points, a foe's wounds as they look. */
        sealed interface Looks {
            val text: String

            data class HitPoints(val hp: Int) : Looks {
                override val text get() = "$hp HP"
            }

            data class Hurt(val wounds: Wounds) : Looks {
                override val text get() = wounds.name.lowercase()
            }
        }
    }
}

/** How an option names an action: by its kind and what it is made with. */
private val KnownAction.Id.key: String
    get() = when (this) {
        is KnownAction.Id.Printed -> "monster:$index"
        is KnownAction.Id.Wielded -> "weapon:$weapon"
        is KnownAction.Id.Thrown -> "throw:$weapon"
        KnownAction.Id.UnarmedStrike -> "unarmed-strike"
        is KnownAction.Id.Cast -> "spell:$spell"
    }

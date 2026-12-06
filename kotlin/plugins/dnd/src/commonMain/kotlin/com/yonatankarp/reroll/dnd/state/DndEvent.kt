package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.SystemEvent

/** What happened to the D&D state. Each carries the outcome, never what the rules would work it out from. */
sealed interface DndEvent : SystemEvent {
    val actor: ActorId

    /**
     * The [actor] took [amount] damage after its defences. A [critical] hit fails two Death Saving Throws of a dying
     * party member, not one; [massive] damage kills outright, as three failures.
     */
    data class Damaged(override val actor: ActorId, val amount: Int, val critical: Boolean, val massive: Boolean) :
        DndEvent {
        init {
            require(amount >= 0) { "Damage can't be $amount" }
        }
    }

    /** The [actor] regained [amount] Hit Points, already kept under its maximum. */
    data class Healed(override val actor: ActorId, val amount: Int) : DndEvent {
        init {
            require(amount >= 0) { "Healing can't be $amount" }
        }
    }

    data class TempHpGained(override val actor: ActorId, val amount: Int) : DndEvent {
        init {
            require(amount >= 0) { "Temporary Hit Points can't be $amount" }
        }
    }

    /**
     * The [actor] rolled a Death Saving Throw: [counts] is the roll the d20 counts as (the natural roll, or what a
     * feature turns it into), a face of the d20, and [total] that with what is added.
     */
    data class DeathSaveRolled(override val actor: ActorId, val counts: Int, val total: Int) : DndEvent {
        init {
            require(counts in 1..Die.D20.sides) { "A d20 counts as 1 to ${Die.D20.sides}, not $counts" }
        }
    }

    /** Someone made the dying [actor] Stable. */
    data class Stabilized(override val actor: ActorId) : DndEvent
}

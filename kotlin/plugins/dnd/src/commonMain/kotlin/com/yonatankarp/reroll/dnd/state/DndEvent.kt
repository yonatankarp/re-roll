package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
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
     * feature turns it into), [total] that with what is added.
     */
    data class DeathSaveRolled(override val actor: ActorId, val counts: Int, val total: Int) : DndEvent

    /** Someone made the dying [actor] Stable. */
    data class Stabilized(override val actor: ActorId) : DndEvent

    /** The [actor] came under [effect], after any it is already under. */
    data class EffectAdded(override val actor: ActorId, val effect: ActiveEffect) : DndEvent

    /** Every effect [source] left on the [actor] ended: only [caster]'s when one is named. */
    data class EffectEnded(override val actor: ActorId, val source: ActiveEffect.Source, val caster: ActorId?) :
        DndEvent

    /** The [actor] no longer has [condition], whatever gave it. */
    data class ConditionRemoved(override val actor: ActorId, val condition: Condition) : DndEvent

    /** The [actor] gained [levels] of Exhaustion, or lost them when below 0. */
    data class ExhaustionChanged(override val actor: ActorId, val levels: Int) : DndEvent

    /** The sixth level of Exhaustion killed the [actor]. */
    data class ExhaustedToDeath(override val actor: ActorId) : DndEvent
}

package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/** What [actor] does with its turn, one of [choices]. */
class TurnOf(val actor: ActorId, choices: List<TurnChoice>) : DndResume {
    val choices: List<TurnChoice> = choices.toList()

    init {
        require(this.choices.isNotEmpty()) { "A turn offers something to do" }
    }

    override fun answered(answer: Option.Id): DndFrame {
        val choice = choices.find { it.option.id == answer } ?: throw Refusal("Not a choice this turn: $answer")
        return DndFrame.TakeAction(actor, choice)
    }

    override fun equals(other: Any?): Boolean = other is TurnOf && other.actor == actor && other.choices == choices

    override fun hashCode(): Int = listOf(actor, choices).hashCode()

    override fun toString(): String = "TurnOf(actor=$actor, choices=$choices)"
}

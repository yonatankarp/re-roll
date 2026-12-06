package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/** What [actor] does with its turn, one of [choices]. */
class TurnOf(val actor: ActorId, choices: List<TurnChoice>) : DndResume {
    val choices: List<TurnChoice> = choices.toList()

    init {
        require(this.choices.isNotEmpty()) { "A turn offers something to do" }
    }

    override fun answered(answer: Option.Id): DndFrame {
        val choice = requireNotNull(choices.find { it.option.id == answer }) { "Not a choice this turn: $answer" }
        return DndFrame.TakeAction(actor, choice)
    }
}

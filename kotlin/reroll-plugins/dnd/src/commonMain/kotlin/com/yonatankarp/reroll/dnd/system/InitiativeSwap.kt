package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/**
 * Right after Initiative is rolled, whether [actor] keeps its place in the order or swaps Initiative with one of the
 * [allies] willing to, in the party's order.
 */
class InitiativeSwap(val actor: ActorId, allies: List<ActorId>) : DndResume {
    val allies: List<ActorId> = allies.toList()

    /** Keeping its place first, then a swap with each ally, labelled here by its id; the view words it by the ally's name. */
    val options: List<Option> get() = listOf(KEEP) + allies.map { Option(Option.Id(it.value), "Swap with ${it.value}") }

    override fun answered(answer: Option.Id): DndFrame {
        if (answer == KEEP.id) return DndFrame.KeepPlace
        val ally = allies.find { it.value == answer.value } ?: throw Refusal("Not an ally to swap Initiative with: $answer")
        return DndFrame.SwapInitiative(actor, ally)
    }

    override fun equals(other: Any?): Boolean = other is InitiativeSwap && other.actor == actor && other.allies == allies

    override fun hashCode(): Int = listOf(actor, allies).hashCode()

    override fun toString(): String = "InitiativeSwap(actor=$actor, allies=$allies)"

    private companion object {
        val KEEP = Option(Option.Id("decline"), "Keep your place")
    }
}

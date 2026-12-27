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
    val offered: List<Offering<Place>>
        get() = listOf(Offering(Place.Keep, KEEP)) +
            allies.map { Offering(Place.SwapWith(it), Option(Option.Id(it.value), "Swap with ${it.value}")) }

    val options: List<Option> get() = offered.map { it.option }

    override fun answered(answer: Option.Id): DndFrame {
        val place = offered.find { it.option.id == answer }?.what ?: throw Refusal("Not an ally to swap Initiative with: $answer")
        return when (place) {
            Place.Keep -> DndFrame.KeepPlace
            is Place.SwapWith -> DndFrame.SwapInitiative(actor, place.ally)
        }
    }

    /** Keeping its place, or swapping Initiative with an [SwapWith.ally]. */
    sealed interface Place {
        data object Keep : Place

        data class SwapWith(val ally: ActorId) : Place
    }

    override fun equals(other: Any?): Boolean = other is InitiativeSwap && other.actor == actor && other.allies == allies

    override fun hashCode(): Int = listOf(actor, allies).hashCode()

    override fun toString(): String = "InitiativeSwap(actor=$actor, allies=$allies)"

    internal companion object {
        val KEEP = Option(Option.Id("decline"), "Keep your place")
    }
}

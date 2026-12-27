package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/** Where [actor] moves: one of [walks], each named by its square, or nowhere. */
class MoveTo(val actor: ActorId, walks: List<Walk>) : DndResume {
    val walks: List<Walk> = walks.toList()

    /**
     * A square for each walk, as "B5 (10 ft)", or "B5 (20 ft, dragging goblin and wolf)" with those it drags, in the
     * order given, each followed by its shorter way there where it has one, as "B5 (5 ft, the shorter way)"; then
     * staying put.
     */
    val offered: List<Offering<Step>>
        get() = walks.flatMap { walk ->
            listOfNotNull(
                Offering(Step.Walking(walk), Option(walk.reach.square.option, walk.label())),
                walk.shorter?.let { Offering(Step.Walking(it, shorter = true), Option(walk.reach.square.shorterOption, it.label(", the shorter way"))) },
            )
        } + Offering(Step.Stay, STAY)

    val options: List<Option> get() = offered.map { it.option }

    override fun answered(answer: Option.Id): DndFrame {
        val step = offered.find { it.option.id == answer }?.what ?: throw Refusal("Not a square to move to: $answer")
        return when (step) {
            Step.Stay -> DndFrame.Stay(actor)
            is Step.Walking -> DndFrame.Move(actor, step.walk.reach.square, step.shorter)
        }
    }

    /** Taking a [Walking.walk], the [Walking.shorter] way to its square or not, or staying put. */
    sealed interface Step {
        data class Walking(val walk: Walk, val shorter: Boolean = false) : Step

        data object Stay : Step
    }

    /** The answer that moves to [square], or stays put with none. */
    internal fun toward(square: Square?): Option.Id = square?.option ?: STAY.id

    override fun equals(other: Any?): Boolean = other is MoveTo && other.actor == actor && other.walks == walks

    override fun hashCode(): Int = listOf(actor, walks).hashCode()

    override fun toString(): String = "MoveTo(actor=$actor, walks=$walks)"

    private companion object {
        val STAY = Option(Option.Id("stay"), "Stay where you are")
    }
}

/** The walk as an option names it: its square and feet, whom it drags, and [way]. */
private fun Walk.label(way: String = ""): String = "${reach.square.name} (${reach.feet} ft$dragging$way)"

/** Whom the walk drags, as ", dragging goblin and wolf", or nothing. */
private val Walk.dragging: String
    get() = if (dragged.isEmpty()) "" else ", dragging ${dragged.joinToString(" and ") { it.actor.value }}"

internal val Square.option: Option.Id get() = Option.Id("$x,$y")

/** The answer that walks to this square by its shorter way. */
internal val Square.shorterOption: Option.Id get() = Option.Id("$x,$y,shorter")

/** A square as a map names it: its column as a letter, A to Z and round again, and its row counted from 1. */
val Square.name: String get() = "${'A' + x % LETTERS}${y + 1}"

private const val LETTERS = 26

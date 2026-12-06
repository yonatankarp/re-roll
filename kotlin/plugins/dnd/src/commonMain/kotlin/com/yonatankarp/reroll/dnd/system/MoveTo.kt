package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.Terrain
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/** Where [actor] moves: one of [reaches], each named by its square, or nowhere. */
class MoveTo(val actor: ActorId, reaches: List<Terrain.Reach>) : DndResume {
    val reaches: List<Terrain.Reach> = reaches.toList()

    /** A square for each reach, as "B5 (10 ft)", in the order given, then staying put. */
    val options: List<Option>
        get() = reaches.map { Option(it.square.option, "${it.square.name} (${it.feet} ft)") } + STAY

    override fun answered(answer: Option.Id): DndFrame {
        if (answer == STAY.id) return DndFrame.Stay(actor)
        val reach = requireNotNull(reaches.find { it.square.option == answer }) { "Not a square to move to: $answer" }
        return DndFrame.Move(actor, reach.square)
    }

    /** The answer that moves to [square], or stays put with none. */
    internal fun toward(square: Square?): Option.Id = square?.option ?: STAY.id

    override fun equals(other: Any?): Boolean = other is MoveTo && other.actor == actor && other.reaches == reaches

    override fun hashCode(): Int = listOf(actor, reaches).hashCode()

    override fun toString(): String = "MoveTo(actor=$actor, reaches=$reaches)"

    private companion object {
        val STAY = Option(Option.Id("stay"), "Stay where you are")
    }
}

private val Square.option: Option.Id get() = Option.Id("$x,$y")

/** A square as a map names it: its column as a letter, A to Z and round again, and its row counted from 1. */
private val Square.name: String get() = "${'A' + x % LETTERS}${y + 1}"

private const val LETTERS = 26

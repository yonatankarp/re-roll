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
     * order given, then staying put.
     */
    val options: List<Option>
        get() = walks.map { Option(it.reach.square.option, "${it.reach.square.name} (${it.reach.feet} ft${it.dragging})") } +
            STAY

    override fun answered(answer: Option.Id): DndFrame {
        if (answer == STAY.id) return DndFrame.Stay(actor)
        val walk = walks.find { it.reach.square.option == answer } ?: throw Refusal("Not a square to move to: $answer")
        return DndFrame.Move(actor, walk.reach.square)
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

/** Whom the walk drags, as ", dragging goblin and wolf", or nothing. */
private val Walk.dragging: String
    get() = if (dragged.isEmpty()) "" else ", dragging ${dragged.joinToString(" and ") { it.actor.value }}"

internal val Square.option: Option.Id get() = Option.Id("$x,$y")

/** A square as a map names it: its column as a letter, A to Z and round again, and its row counted from 1. */
val Square.name: String get() = "${'A' + x % LETTERS}${y + 1}"

private const val LETTERS = 26

package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/**
 * Where [actor] aims its [spell]'s area, cast with the higher [slot] chosen or else the lowest that will do: each of the
 * [squares] in range, as the caster weighs them, with whom it catches there; or something else.
 */
class AimArea(val actor: ActorId, val spell: Spell.Id, val slot: Spell.Level?, squares: List<Aim>) : DndResume {
    val squares: List<Aim> = squares.toList()

    /** Each square by its column and row ("5,1"), named as on a battle map with whom it catches, then turning back. */
    val options: List<Option>
        get() = squares.map { Option(it.square.option, "${it.square.name}: ${describeCaught(it.caught)}") } + BACK

    /** Casting it at the square answered, or turning back. */
    override fun answered(answer: Option.Id): DndFrame {
        if (options.none { it.id == answer }) throw Refusal("Not a square to aim at now: $answer")
        if (answer == BACK.id) return DndFrame.ChooseSomethingElse
        val (x, y) = answer.value.split(",").map(String::toInt)
        return DndFrame.CastInArea(actor, spell, slot, Square(x, y))
    }

    /**
     * A [square] to aim at, and the creatures the area has [caught] there, in the fight's order; none in a save from
     * before they were kept.
     */
    class Aim(val square: Square, caught: List<ActorId>) {
        val caught: List<ActorId> = caught.toList()

        override fun equals(other: Any?): Boolean = other is Aim && other.square == square && other.caught == caught

        override fun hashCode(): Int = listOf(square, caught).hashCode()

        override fun toString(): String = "Aim(square=$square, caught=$caught)"
    }

    override fun equals(other: Any?): Boolean = other is AimArea && other.actor == actor && other.spell == spell &&
        other.slot == slot && other.squares == squares

    override fun hashCode(): Int = listOf(actor, spell, slot, squares).hashCode()

    override fun toString(): String = "AimArea(actor=$actor, spell=$spell, slot=$slot, squares=$squares)"

    private companion object {
        val BACK = Option(Option.Id("back"), "Choose something else")
    }
}

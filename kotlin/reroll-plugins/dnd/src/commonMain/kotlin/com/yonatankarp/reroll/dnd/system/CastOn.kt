package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/**
 * Between fights, on whom of the [targets] it would help [caster] casts its [spell], as a ritual where [ritual] says,
 * or none after all.
 */
class CastOn(val caster: ActorId, val spell: Spell.Id, val ritual: Boolean, targets: List<ActorId>) : DndResume {
    val targets: List<ActorId> = targets.toList()

    init {
        require(this.targets.isNotEmpty()) { "A spell is cast on one of those it helps" }
    }

    /** Each member it would help, labelled here by its id, then never mind; the view words them by name. */
    val options: List<Option> get() = targets.map { Option(Option.Id(it.value), "On ${it.value}") } + NEVER_MIND

    override fun answered(answer: Option.Id): DndFrame {
        if (answer == NEVER_MIND.id) return DndFrame.ChooseSomethingElse
        val target = targets.find { it.value == answer.value } ?: throw Refusal("Not one the spell would help: $answer")
        return DndFrame.CastBetween(caster, spell, ritual, target)
    }

    override fun equals(other: Any?): Boolean =
        other is CastOn && other.caster == caster && other.spell == spell && other.ritual == ritual && other.targets == targets

    override fun hashCode(): Int = listOf(caster, spell, ritual, targets).hashCode()

    override fun toString(): String = "CastOn(caster=$caster, spell=$spell, ritual=$ritual, targets=$targets)"

    companion object {
        /** Casting nothing after all. */
        val NEVER_MIND = Option(Option.Id("never-mind"), "Never mind")
    }
}

package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/** Which of the [conditions] [caster]'s [spell] gives [target], which failed its save against it. */
class ChooseCondition(val caster: ActorId, val spell: Spell.Id, val target: ActorId, conditions: List<Condition>) : DndResume {
    val conditions: List<Condition> = conditions.toList()

    init {
        require(this.conditions.isNotEmpty()) { "A condition is picked from at least one" }
    }

    /** Each condition by its name. */
    val offered: List<Offering<Condition>> get() = conditions.map { Offering(it, Option(Option.Id(it.name), it.name)) }

    val options: List<Option> get() = offered.map { it.option }

    /** The target given the condition answered. */
    override fun answered(answer: Option.Id): DndFrame {
        val condition = requireNotNull(offered.find { it.option.id == answer }?.what) { "Not a condition offered now: $answer" }
        return DndFrame.GiveCondition(caster, spell, target, condition)
    }

    override fun equals(other: Any?): Boolean = other is ChooseCondition && other.caster == caster && other.spell == spell &&
        other.target == target && other.conditions == conditions

    override fun hashCode(): Int = listOf(caster, spell, target, conditions).hashCode()

    override fun toString(): String = "ChooseCondition(caster=$caster, spell=$spell, target=$target, conditions=$conditions)"
}

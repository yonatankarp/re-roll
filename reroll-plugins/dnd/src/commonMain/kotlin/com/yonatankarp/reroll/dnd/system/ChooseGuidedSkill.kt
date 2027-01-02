package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/** Which of the [skills] [caster]'s [spell] guides [target] in, adding its dice to the checks made with it. */
class ChooseGuidedSkill(val caster: ActorId, val spell: Spell.Id, val target: ActorId, skills: List<Skill>) : DndResume {
    val skills: List<Skill> = skills.toList()

    init {
        require(this.skills.isNotEmpty()) { "A skill is picked from at least one" }
    }

    /** Each skill by its name. */
    val offered: List<Offering<Skill>> get() = skills.map { Offering(it, Option(Option.Id(it.name), it.name)) }

    val options: List<Option> get() = offered.map { it.option }

    /** The target guided in the skill answered. */
    override fun answered(answer: Option.Id): DndFrame {
        val skill = requireNotNull(offered.find { it.option.id == answer }?.what) { "Not a skill offered now: $answer" }
        return DndFrame.Guide(caster, spell, target, skill)
    }

    override fun equals(other: Any?): Boolean = other is ChooseGuidedSkill && other.caster == caster && other.spell == spell &&
        other.target == target && other.skills == skills

    override fun hashCode(): Int = listOf(caster, spell, target, skills).hashCode()

    override fun toString(): String = "ChooseGuidedSkill(caster=$caster, spell=$spell, target=$target, skills=$skills)"
}

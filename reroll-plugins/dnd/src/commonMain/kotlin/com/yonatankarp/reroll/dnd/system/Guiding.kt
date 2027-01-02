package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal

/** [caster]'s choice of which of the [skills] its [spell] guides [target] in. */
internal fun guidedSkillToChoose(caster: ActorId, spell: Spell.Id, target: ActorId, skills: List<Skill>): Decision<DndFrame, DndResume> {
    val choice = ChooseGuidedSkill(caster, spell, target, skills)
    return Decision("dnd5.5e:option:${target.value}", caster, "Which effect on ${target.value}?", choice.options, choice)
}

/**
 * What [frame]'s guidance leaves on its target: the spell's dice added to its checks with the skill picked, for as long
 * as the caster keeps Concentration, at most the spell's minutes.
 */
internal fun DndState.guided(frame: DndFrame.Guide, rulebook: Rulebook): List<Occurrence<DndEvent>> {
    val caster = actors.getValue(frame.caster)
    val spell = caster.castingSpell(frame.spell, rulebook) ?: throw Refusal("${frame.caster.value} has no spell ${frame.spell}")
    val guidance = (spell.resolves as? Automatic.Gives)?.gift as? Automatic.Guidance ?: throw Refusal("${frame.spell} guides no one")
    val effect = ActiveEffect(
        ActiveEffect.Source.ofSpell(frame.spell), frame.caster,
        ActiveEffect.What.Changes(Modifier.Adds(RollBonus(RollBonus.Roll.Checks, guidance.dice, skill = frame.skill))),
        ActiveEffect.Lasts.WhileConcentrating, runsOutAfter(caster, spell),
    )
    return listOf(Occurrence.Own(DndEvent.EffectAdded(frame.target, effect)))
}

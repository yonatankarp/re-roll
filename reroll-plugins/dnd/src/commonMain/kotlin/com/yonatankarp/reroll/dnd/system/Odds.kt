package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * How likely a roll is to go the roller's way, as a DM says it without naming the number behind the screen: likely, even
 * odds, or a long shot.
 */
enum class Odds {
    Likely,
    EvenOdds,
    LongShot,
    ;

    companion object {
        /** The odds of a [chance] from 0 to 1: likely above three in five, a long shot below two in five, else even. */
        fun of(chance: Double): Odds = when {
            chance > LIKELY -> Likely
            chance < LONG_SHOT -> LongShot
            else -> EvenOdds
        }
    }
}

/**
 * The odds that [actor]'s [choice] on its turn goes its way, told only to the party: an attack hitting its target, with
 * the likely edge ([hitChance]); a spell cast at one creature with a saving throw, the target failing it; a check made
 * to Hide, Stabilize, Study, Escape or Break Free succeeding ([checkChance]); a Grapple, a Shove or a flask thrown, the
 * foe failing its save. None for a foe of the party, and none for any other choice: one with no roll, an area, several targets, a
 * scroll's reading, a feature's use, an object smashed or a door forced. Forcing a door is a check against its
 * `forceDc`, but whether and how its odds are shown waits for the owner (#416, "forcing a door").
 */
fun DndState.oddsOf(actor: Actor, choice: TurnChoice, rulebook: Rulebook): Odds? {
    if (actor.side != Actor.Side.Party) return null
    val chance = when (choice) {
        is TurnChoice.Use -> hit(actor, choice.action, choice.target, rulebook)
        is TurnChoice.OffHand -> hit(actor, choice.action, choice.target, rulebook)
        is TurnChoice.Cast -> cast(actor, choice, rulebook)
        is TurnChoice.Hide -> actor.checkChance(DndCheck.OfSkill(Skill.Stealth, HIDE_DC), this, rulebook)
        is TurnChoice.Stabilise -> actor.checkChance(DndCheck.OfSkill(Skill.Medicine, STABILISE_DC), this, rulebook)
        is TurnChoice.Study -> actor.checkChance(DndCheck.OfSkill(choice.skill, STUDY_DC), this, rulebook)
        is TurnChoice.BreakFree -> actor.checkChance(DndCheck.OfSkill(choice.skill, choice.dc), this, rulebook)
        is TurnChoice.Escape -> actor.grapples().find { it.caster == choice.grappler && it.source == choice.source }
            ?.let { actor.checkChance(DndCheck.OfSkill(actor.escapeSkill(rulebook), escapeDc(it, rulebook)), this, rulebook) }
        is TurnChoice.Grapple -> actors[choice.foe]?.let { 1 - it.saveChance(it.betterSave(rulebook), choice.dc.value, rulebook) }
        is TurnChoice.Shove -> actors[choice.foe]?.let { 1 - it.saveChance(it.betterSave(rulebook), choice.dc.value, rulebook) }
        is TurnChoice.UseItem -> rulebook.item(choice.item)?.thrown?.let { thrown ->
            actors[choice.aim.target]?.let { 1 - it.saveChance(thrown.save, thrown.dcOf(actor, rulebook).value, rulebook) }
        }
        TurnChoice.Pass, TurnChoice.DeathSave, is TurnChoice.Move, is TurnChoice.StandUp, is TurnChoice.Dash, is TurnChoice.Disengage,
        is TurnChoice.Dodge, TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse, is TurnChoice.HelpAttack, is TurnChoice.HelpCheck,
        is TurnChoice.Shake, is TurnChoice.PickUp, is TurnChoice.Flee, is TurnChoice.Drink, is TurnChoice.Read, is TurnChoice.MoveMark,
        is TurnChoice.Extend, is TurnChoice.UseFeature, is TurnChoice.Smash, is TurnChoice.Door,
        -> null
    }
    return chance?.let(Odds::of)
}

/** The chance [attacker]'s known [action] hits [target]; none for an action it doesn't know or a target not in the run. */
private fun DndState.hit(attacker: Actor, action: KnownAction.Id, target: ActorId, rulebook: Rulebook): Double? {
    val known = attacker.knownActions(rulebook).find { it.id == action } ?: return null
    return actors[target]?.let { hitChance(attacker, it, known, rulebook) }
}

/**
 * The chance [cast] at one creature goes [caster]'s way: the target failing the spell's saving throw against the caster's
 * spell save DC; none for a spell aimed any other way or cast with no saving throw.
 */
private fun DndState.cast(caster: Actor, cast: TurnChoice.Cast, rulebook: Rulebook): Double? {
    val aim = cast.aim as? TurnChoice.Cast.Aim.At ?: return null
    val spell = caster.spells(rulebook).find { it.id == cast.spell } ?: return null
    val save = spell.resolves as? Spell.Resolution.Save ?: return null
    return actors[aim.target]?.let { 1 - it.saveChance(save.ability, caster.spellSaveDc(spell.id, rulebook), rulebook) }
}

private const val LIKELY = 0.60

private const val LONG_SHOT = 0.40

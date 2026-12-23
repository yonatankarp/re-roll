package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic.Ward
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier

// Spells that ward a creature by its Armor Class: Mage Armor's base and Shield of Faith's bonus cast on a turn, and
// Shield's bonus cast with the Reaction when an attack roll hits.

/**
 * The effect [caster]'s [spell] leaves with its [ward]: a base Armor Class until the fight ends, a bonus to it until
 * the caster's next turn starts, or one while the caster keeps Concentration, running out as [runsOut] says.
 */
internal fun wardOf(caster: Actor, spell: Spell, ward: Ward, runsOut: ActiveEffect.RunsOut? = null): ActiveEffect {
    val source = ActiveEffect.Source.ofSpell(spell.id)
    val (modifier, lasts) = when (ward) {
        is Ward.BaseArmorClass -> Modifier.ArmorClassBase(ward.base) to ActiveEffect.Lasts.UntilEnded
        is Ward.RaisedArmorClass -> Modifier.ArmorClassBonus(ward.bonus) to ActiveEffect.Lasts.UntilCastersNextTurn
        is Ward.HeldArmorClass -> Modifier.ArmorClassBonus(ward.bonus) to ActiveEffect.Lasts.WhileConcentrating
    }
    return ActiveEffect(source, caster.id, ActiveEffect.What.Changes(modifier), lasts, runsOut)
}

/**
 * The Reaction [this] creature may take when an attack roll of [total] hits it at [armorClass] (its cover counted):
 * casting the first spell it knows cast so that raises its Armor Class enough to turn the hit into a miss, with the
 * lowest slot left that will do. None on a Critical Hit, nor while it has no Reaction or no such slot or is
 * Incapacitated (an attack is never rolled at a creature already down). A slot already spent on its own turn doesn't
 * stop it.
 */
internal fun Actor.wardFor(total: Int, armorClass: Int, critical: Boolean, rulebook: Rulebook): Reaction.Cast? {
    if (critical || !budget.reaction || isIncapacitated) return null
    return spells(rulebook).firstNotNullOfOrNull { spell ->
        raisedBy(spell)?.takeIf { total < armorClass + it.bonus }?.let { slotToSpend(spell) }?.let { Reaction.Cast(spell.id, it) }
    }
}

/**
 * [this] creature casting [ward]'s spell with its Reaction: it spends its Reaction, then the slot, and is warded until
 * its next turn starts. Casting it gives no hiding away.
 */
internal fun Actor.wardCast(ward: Reaction.Cast, rulebook: Rulebook): List<DndEvent> {
    val spell = spells(rulebook).first { it.id == ward.spell }
    return listOf(
        DndEvent.BudgetSpent(id, spell.castingTime.part, spell.id),
        DndEvent.ResourceSpent(id, spellSlot(ward.slot), 1),
        DndEvent.EffectAdded(id, wardOf(this, spell, checkNotNull(raisedBy(spell)))),
    )
}

/**
 * Whether [this] creature could take [reaction] as offered: it knows the spell, the spell raises Armor Class cast with
 * the Reaction, and the slot is of the spell's level or higher.
 */
internal fun Actor.canTake(reaction: Reaction, rulebook: Rulebook): Boolean = when (reaction) {
    is Reaction.Cast -> spells(rulebook).find { it.id == reaction.spell }
        ?.let { spell -> raisedBy(spell) != null && reaction.slot >= spell.level } == true
}

/** Whether [this] creature knows a spell it casts with its Reaction, which it keeps its Reaction for. */
internal fun Actor.keepsItsReaction(rulebook: Rulebook): Boolean =
    spells(rulebook).any { it.castingTime == Spell.CastingTime.Reaction }

/** The bonus to Armor Class [spell] gives, cast with the Reaction; null for any other spell. */
private fun raisedBy(spell: Spell): Ward.RaisedArmorClass? {
    if (spell.castingTime != Spell.CastingTime.Reaction) return null
    return when (val resolves = spell.resolves) {
        is Spell.Resolution.Automatic.Gives -> when (val gift = resolves.gift) {
            is Ward.RaisedArmorClass -> gift
            is Ward.BaseArmorClass, is Ward.HeldArmorClass, is Spell.Resolution.Automatic.Bonuses, is Spell.Resolution.Automatic.Healing,
            is Spell.Resolution.Automatic.Toughness, is Spell.Resolution.Automatic.Cure, is Spell.Resolution.Automatic.Mark,
            is Spell.Resolution.Automatic.Favor,
            -> null
        }
        is Spell.Resolution.Attack, is Spell.Resolution.Save, is Spell.Resolution.Automatic.Darts -> null
    }
}

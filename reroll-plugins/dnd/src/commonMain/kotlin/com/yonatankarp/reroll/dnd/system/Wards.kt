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
 * The effect [caster]'s [spell] leaves with its [ward]: a base Armor Class for its whole hours, through fights and the
 * time between them, a bonus to it until the caster's next turn starts, or one while the caster keeps Concentration,
 * running out as [runsOut] says.
 */
internal fun wardOf(caster: Actor, spell: Spell, ward: Ward, runsOut: ActiveEffect.RunsOut? = null): ActiveEffect {
    val source = ActiveEffect.Source.ofSpell(spell.id)
    val (modifier, lasts) = when (ward) {
        is Ward.BaseArmorClass -> Modifier.ArmorClassBase(ward.base) to ActiveEffect.Lasts.UntilEnded
        is Ward.RaisedArmorClass -> Modifier.ArmorClassBonus(ward.bonus) to ActiveEffect.Lasts.UntilCastersNextTurn
        is Ward.HeldArmorClass -> Modifier.ArmorClassBonus(ward.bonus) to ActiveEffect.Lasts.WhileConcentrating
    }
    return ActiveEffect(source, caster.id, ActiveEffect.What.Changes(modifier), lasts, runsOut, lingers = lingers(ward))
}

// A base Armor Class lasts its whole hours past the fight; part of an hour is not counted, so one of less than an hour
// ends with the fight it was cast in, and is not cast between fights.
// shortcut: time is counted in whole hours, so a ward of 90 minutes lasts one; count minutes once the clock does.
private fun lingers(ward: Ward): ActiveEffect.Lingers.Lasting? = when (ward) {
    is Ward.BaseArmorClass -> (ward.minutes / MINUTES_AN_HOUR).takeIf { it >= 1 }?.let(ActiveEffect.Lingers::Lasting)
    is Ward.RaisedArmorClass, is Ward.HeldArmorClass -> null
}

/** The minutes of an hour, the least a ward lasts to outlast the fight. */
internal const val MINUTES_AN_HOUR = 60

/**
 * The Reaction [this] creature may take when an attack roll of [total] hits it at [armorClass] (its cover counted):
 * casting the first spell it knows cast so that raises its Armor Class enough to turn the hit into a miss, with the
 * lowest slot left that will do. None on a Critical Hit, nor while it has no Reaction or no such slot or is
 * Incapacitated (an attack is never rolled at a creature already down), nor with its hands too full for the spell
 * ([handsTooFullFor]) or without what its Material components ask ([hasFreeMaterialFor]). A slot already spent on
 * its own turn doesn't stop it.
 */
internal fun Actor.wardFor(total: Int, armorClass: Int, critical: Boolean, rulebook: Rulebook): Reaction.Cast? {
    if (critical || !budget.reaction || isIncapacitated) return null
    return spells(rulebook).firstNotNullOfOrNull { spell ->
        raisedBy(spell)?.takeIf { total < armorClass + it.bonus && !handsTooFullFor(spell, rulebook) }
            ?.takeIf { hasFreeMaterialFor(spell, rulebook) }
            ?.let { slotToSpend(spell) }?.let { Reaction.Cast(spell.id, it) }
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

/** Whether [this] creature knows a spell it casts with its Reaction, which it keeps its Reaction for. */
internal fun Actor.keepsItsReaction(rulebook: Rulebook): Boolean =
    spells(rulebook).any { it.castingTime == Spell.CastingTime.Reaction }

/** The bonus to Armor Class [spell] gives, cast with the Reaction; null for any other spell. */
internal fun raisedBy(spell: Spell): Ward.RaisedArmorClass? {
    if (spell.castingTime != Spell.CastingTime.Reaction) return null
    return when (val resolves = spell.resolves) {
        is Spell.Resolution.Automatic.Gives -> when (val gift = resolves.gift) {
            is Ward.RaisedArmorClass -> gift
            is Ward.BaseArmorClass, is Ward.HeldArmorClass, is Spell.Resolution.Automatic.Bonuses, is Spell.Resolution.Automatic.Guidance, is Spell.Resolution.Automatic.Healing,
            is Spell.Resolution.Automatic.Toughness, is Spell.Resolution.Automatic.Cure, is Spell.Resolution.Automatic.Mark,
            is Spell.Resolution.Automatic.Favor, is Spell.Resolution.Automatic.Revival, is Spell.Resolution.Automatic.Glows,
            Spell.Resolution.Automatic.Stabilize,
            -> null
        }
        is Spell.Resolution.Attack, is Spell.Resolution.Save, is Spell.Resolution.Automatic.Darts -> null
    }
}

/** The effects of Mage Armor and the like that end as [this] puts on armour, which a base Armor Class does not outlast. */
internal fun Actor.wardsEndedByArmour(): List<DndEvent> =
    effects.filter { it.modifier is Modifier.ArmorClassBase }.distinctBy { it.source to it.caster }
        .map { DndEvent.EffectEnded(id, it.source, it.caster) }

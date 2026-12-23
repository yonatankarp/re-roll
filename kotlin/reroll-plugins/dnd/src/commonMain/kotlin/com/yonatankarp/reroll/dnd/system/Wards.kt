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
 * What [this] creature does with its Reaction when an attack roll of [total] hits it at [armorClass] (its cover
 * counted): casts the first spell it knows cast so that raises its Armor Class enough to turn the hit into a miss. It
 * spends its Reaction, then the lowest slot left that will do, and is warded until its next turn starts. Nothing on a
 * Critical Hit, nor while it has no Reaction or no such slot or is Incapacitated (an attack is never rolled at a
 * creature already down). A slot already spent on its own turn doesn't stop it, and casting it gives no hiding away.
 */
internal fun Actor.wardedFrom(total: Int, armorClass: Int, critical: Boolean, rulebook: Rulebook): List<DndEvent> {
    if (critical || !budget.reaction || isIncapacitated) return emptyList()
    val (spell, ward) = spells(rulebook).firstNotNullOfOrNull { spell ->
        raisedBy(spell)?.takeIf { total < armorClass + it.bonus && slotToSpend(spell) != null }?.let { spell to it }
    } ?: return emptyList()
    val slot = checkNotNull(slotToSpend(spell))
    return listOf(
        DndEvent.BudgetSpent(id, spell.castingTime.part, spell.id),
        DndEvent.ResourceSpent(id, spellSlot(slot), 1),
        DndEvent.EffectAdded(id, wardOf(this, spell, ward)),
    )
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
            is Spell.Resolution.Automatic.Favor, is Spell.Resolution.Automatic.Revival,
            -> null
        }
        is Spell.Resolution.Attack, is Spell.Resolution.Save, is Spell.Resolution.Automatic.Darts -> null
    }
}

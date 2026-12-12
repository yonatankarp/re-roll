package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier

// What an effect does to the spells of one class, as Innate Sorcery does to a sorcerer's: the spells answered at the
// levels taken in that class.

/** Whether [this] creature's attack rolls with [spell] have Advantage from an effect on the spells of [spell]'s class. */
internal fun Actor.favoured(spell: Spell.Id): Boolean =
    effects.mapNotNull { it.modifier?.favouredClass }.any { spell in classSpells(it) }

/**
 * [this] creature's spell save DC for [spell]: its own, and what its effects add for the spells of the class [spell] is
 * of, once for each source however many such effects that source leaves; for no spell, as a feature's save, its own.
 */
internal fun Actor.spellSaveDc(spell: Spell.Id?, rulebook: Rulebook): Int = numbers(rulebook).spellSaveDc +
    effects.filter { effect -> effect.modifier?.raisedDc?.let { spell != null && spell in classSpells(it.characterClass) } == true }
        .distinctBy { it.source }
        .sumOf { it.modifier?.raisedDc?.bonus ?: 0 }

private fun Actor.classSpells(characterClass: CharacterClass.Id): Set<Spell.Id> = build?.spellsAnsweredAt(characterClass).orEmpty()

/** The class whose spells this modifier gives Advantage on the attack rolls of; null for any other modifier. */
private val Modifier.favouredClass: CharacterClass.Id?
    get() = when (this) {
        is Modifier.AdvantageOnSpellAttacksOf -> characterClass
        is Modifier.Adds, is Modifier.ArmorClassBase, is Modifier.ArmorClassBonus, is Modifier.MaxHpBonus,
        is Modifier.DamageAtTurnEnd, is Modifier.Resists, is Modifier.Marked, is Modifier.DamageBonus, is Modifier.AdvantageOnChecksWith,
        is Modifier.AdvantageOnSavesWith, is Modifier.SpellSaveDcBonusFor, Modifier.NoSpells, Modifier.NoHealing,
        Modifier.OpenToTheNextAttack, Modifier.AdvantageOnChecks, Modifier.AdvantageOnItsNextAttack,
        Modifier.DisadvantageOnItsNextAttack, Modifier.Slowed, Modifier.CannotMove, Modifier.Halted, Modifier.NoOpportunityAttacks,
        -> null
    }

/** This modifier when it raises the save DC of one class's spells; null for any other modifier. */
private val Modifier.raisedDc: Modifier.SpellSaveDcBonusFor?
    get() = when (this) {
        is Modifier.SpellSaveDcBonusFor -> this
        is Modifier.Adds, is Modifier.ArmorClassBase, is Modifier.ArmorClassBonus, is Modifier.MaxHpBonus,
        is Modifier.DamageAtTurnEnd, is Modifier.Resists, is Modifier.Marked, is Modifier.DamageBonus, is Modifier.AdvantageOnChecksWith,
        is Modifier.AdvantageOnSavesWith, is Modifier.AdvantageOnSpellAttacksOf, Modifier.NoSpells, Modifier.NoHealing,
        Modifier.OpenToTheNextAttack, Modifier.AdvantageOnChecks, Modifier.AdvantageOnItsNextAttack,
        Modifier.DisadvantageOnItsNextAttack, Modifier.Slowed, Modifier.CannotMove, Modifier.Halted, Modifier.NoOpportunityAttacks,
        -> null
    }

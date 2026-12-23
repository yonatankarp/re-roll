package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier

// What an effect does to the spells of one class, as Innate Sorcery does to a sorcerer's: the spells answered at the
// levels taken in that class.

/** Whether [this] creature's attack rolls with [spell] have Advantage from an effect on the spells of [spell]'s class. */
internal fun Actor.favoured(spell: Spell.Id): Boolean =
    effects.mapNotNull { (it.modifier as? Modifier.AdvantageOnSpellAttacksOf)?.characterClass }.any { spell in classSpells(it) }

/**
 * [this] creature's spell save DC for [spell]: its own for that spell, and what its effects add for the spells of the
 * class [spell] is of, once for each source however many such effects that source leaves; for no spell, as a feature's
 * save, its own.
 */
internal fun Actor.spellSaveDc(spell: Spell.Id?, rulebook: Rulebook): Int = ownSpellSaveDc(spell, rulebook) +
    effects.filter { effect -> effect.raisedDc?.let { spell != null && spell in classSpells(it.characterClass) } == true }
        .distinctBy { it.source }
        .sumOf { it.raisedDc?.bonus ?: 0 }

// A spell its species, background or a feat gives is no class's, nor is one learned at another class's level.
// shortcut: a subclass's always-prepared spells (Draconic Spells) aren't counted, so play weaker; count them when a
// passive's prepared spells say which class grants them.
private fun Actor.classSpells(characterClass: CharacterClass.Id): Set<Spell.Id> = build?.spellsAnsweredAt(characterClass).orEmpty()

/** This effect's modifier when it raises the save DC of one class's spells; null for any other. */
private val ActiveEffect.raisedDc: Modifier.SpellSaveDcBonusFor?
    get() = modifier as? Modifier.SpellSaveDcBonusFor

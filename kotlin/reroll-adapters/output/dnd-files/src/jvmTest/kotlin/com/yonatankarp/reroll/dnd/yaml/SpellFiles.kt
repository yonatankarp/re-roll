package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet

/** What every spell of these tests writes before its own keys: an id, a name, a school, classes and its words. */
private const val A_SPELL = "id: 'a:spell/x', name: X, school: evocation, classes: ['srd52:class/wizard'], castingTime: Action, " +
    "range: 60 feet, components: V, text: T, automation: full"

/** The spell a:spell/x of the adventure a, with [keys] written after the rest. */
fun aSpellWith(keys: String): SpellEntry = readOf("spells/s.yaml", "a:spell/x", "{ $A_SPELL, $keys }")

/** What the author of the adventure a is told of the spell a:spell/x with [keys] written after the rest. */
fun toldOfASpellWith(keys: String): List<String> = toldOf("spells/s.yaml", "{ $A_SPELL, $keys }")

/** A level 1 spell lasting no time, whose activation is [activation], written as a map's keys. */
fun aSpellCast(activation: String): SpellEntry = aSpellWith("level: 1, duration: instantaneous, activation: { $activation }")

/** The pieces not played of a level 1 spell lasting no time, whose activation is [activation], beside its school and components. */
fun toldOfASpellCast(activation: String): List<NotPlayedYet> = aSpellCast(activation).notPlayed.drop(2)

/** A fire bolt's resolution: a spell attack of 1d10 Fire. */
const val A_SPELL_ATTACK = "resolution: { kind: attack, attack: { type: spell }, damage: [{ amount: { dice: 1d10 }, type: fire }] }"

/** A foe within 120 feet. */
const val ONE_FOE = "targeting: { creatures: 1, range: 120, side: enemy }"

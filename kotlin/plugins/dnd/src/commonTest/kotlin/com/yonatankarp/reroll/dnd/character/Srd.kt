package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CharacterClass.HitDie.D10
import com.yonatankarp.reroll.dnd.character.CharacterClass.HitDie.D6
import com.yonatankarp.reroll.dnd.character.CharacterClass.HitDie.D8
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.FULL_CASTER
import com.yonatankarp.reroll.dnd.spellcasting.HALF_CASTER
import com.yonatankarp.reroll.dnd.spellcasting.PACT_MAGIC
import com.yonatankarp.reroll.dnd.spellcasting.SpellSlots
import com.yonatankarp.reroll.kernel.content.ContentId

// Classes and backgrounds as a build reads them, transcribed from plugins/rules/srd52 (classes/*.yaml,
// backgrounds/core.yaml); the slot tables are the spellcasting fixtures'.

fun classId(text: String) = CharacterClass.Id(requireNotNull(ContentId.parse(text)))

/** A class for a test: a d8, no saving throws and 20 levels without slots unless the test says otherwise. */
fun characterClass(
    id: String = "test:class/plain",
    hitDie: CharacterClass.HitDie = CharacterClass.HitDie.D8,
    savingThrows: Set<Ability> = emptySet(),
    levels: Map<Level, SpellSlots> = NO_SLOTS,
    pactMagic: Boolean = false,
) = CharacterClass(classId(id), hitDie, savingThrows, levels, pactMagic)

private fun byLevel(rows: List<SpellSlots>) = rows.withIndex().associate { (index, row) -> Level.of(index + 1) to row }

private val NO_SLOTS = byLevel(List(20) { SpellSlots.None })

val FIGHTER = characterClass("srd52:class/fighter", D10, setOf(Strength, Constitution))
val ROGUE = characterClass("srd52:class/rogue", D8, setOf(Dexterity, Intelligence))
val CLERIC = characterClass("srd52:class/cleric", D8, setOf(Wisdom, Charisma), byLevel(FULL_CASTER))
val WIZARD = characterClass("srd52:class/wizard", D6, setOf(Intelligence, Wisdom), byLevel(FULL_CASTER))
val PALADIN = characterClass("srd52:class/paladin", D10, setOf(Wisdom, Charisma), byLevel(HALF_CASTER))
val RANGER = characterClass("srd52:class/ranger", D10, setOf(Strength, Dexterity), byLevel(HALF_CASTER))
val SORCERER = characterClass("srd52:class/sorcerer", D6, setOf(Constitution, Charisma), byLevel(FULL_CASTER))
val WARLOCK = characterClass("srd52:class/warlock", D8, setOf(Wisdom, Charisma), byLevel(PACT_MAGIC), pactMagic = true)

val SOLDIER = Background(setOf(Strength, Dexterity, Constitution), setOf(Skill.Athletics, Skill.Intimidation))
val CRIMINAL = Background(setOf(Dexterity, Constitution, Intelligence), setOf(Skill.SleightOfHand, Skill.Stealth))
val ACOLYTE = Background(setOf(Intelligence, Wisdom, Charisma), setOf(Skill.Insight, Skill.Religion))
val SAGE = Background(setOf(Constitution, Intelligence, Wisdom), setOf(Skill.Arcana, Skill.History))

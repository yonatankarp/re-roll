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
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.feature.ALERT
import com.yonatankarp.reroll.dnd.feature.MAGIC_INITIATE
import com.yonatankarp.reroll.dnd.feature.SAVAGE_ATTACKER
import com.yonatankarp.reroll.dnd.equipment.ArmorTraining
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.equipment.WeaponTraining
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.FULL_CASTER
import com.yonatankarp.reroll.dnd.spellcasting.HALF_CASTER
import com.yonatankarp.reroll.dnd.spellcasting.PACT_MAGIC
import com.yonatankarp.reroll.dnd.spellcasting.SpellSlots
import com.yonatankarp.reroll.kernel.content.ContentId

// Classes and backgrounds as a build reads them, transcribed from plugins/rules/srd52 (classes/*.yaml,
// backgrounds/core.yaml, with the feat each gives); the slot tables are the spellcasting fixtures'.

fun classId(text: String) = CharacterClass.Id(requireNotNull(ContentId.parse(text)))

/**
 * A class for a test: a d8, no saving throws, 20 levels without slots, simple weapons only, no armour and no
 * spellcasting, unless the test says otherwise.
 */
fun characterClass(
    id: String = "test:class/plain",
    hitDie: CharacterClass.HitDie = CharacterClass.HitDie.D8,
    savingThrows: Set<Ability> = emptySet(),
    levels: Map<Level, SpellSlots> = NO_SLOTS,
    pactMagic: Boolean = false,
    weapons: WeaponTraining = SIMPLE_WEAPONS,
    armor: ArmorTraining = NO_ARMOR,
    spellcasting: Ability? = null,
) = CharacterClass(classId(id), hitDie, savingThrows, levels, pactMagic, weapons, armor, spellcasting)

private val SIMPLE_WEAPONS = WeaponTraining(setOf(Weapon.Category.Simple), null)
private val ALL_WEAPONS = WeaponTraining(setOf(Weapon.Category.Simple, Weapon.Category.Martial), null)
private val NO_ARMOR = ArmorTraining(emptySet(), shields = false)
private val LIGHT = Armor.Type.Light
private val MEDIUM = Armor.Type.Medium
private val HEAVY = Armor.Type.Heavy

private fun byLevel(rows: List<SpellSlots>) = rows.withIndex().associate { (index, row) -> Level.of(index + 1) to row }

private val NO_SLOTS = byLevel(List(20) { SpellSlots.None })

val FIGHTER = characterClass(
    "srd52:class/fighter", D10, setOf(Strength, Constitution),
    weapons = ALL_WEAPONS, armor = ArmorTraining(setOf(LIGHT, MEDIUM, HEAVY), shields = true),
)
val ROGUE = characterClass(
    "srd52:class/rogue", D8, setOf(Dexterity, Intelligence),
    weapons = WeaponTraining(
        setOf(Weapon.Category.Simple, Weapon.Category.Martial),
        setOf(Weapon.Property.Finesse, Weapon.Property.Light),
    ),
    armor = ArmorTraining(setOf(LIGHT), shields = false),
)
val CLERIC = characterClass(
    "srd52:class/cleric", D8, setOf(Wisdom, Charisma), byLevel(FULL_CASTER),
    armor = ArmorTraining(setOf(LIGHT, MEDIUM), shields = true), spellcasting = Wisdom,
)
val WIZARD = characterClass(
    "srd52:class/wizard", D6, setOf(Intelligence, Wisdom), byLevel(FULL_CASTER), spellcasting = Intelligence,
)
val PALADIN = characterClass(
    "srd52:class/paladin", D10, setOf(Wisdom, Charisma), byLevel(HALF_CASTER),
    weapons = ALL_WEAPONS, armor = ArmorTraining(setOf(LIGHT, MEDIUM, HEAVY), shields = true), spellcasting = Charisma,
)
val RANGER = characterClass(
    "srd52:class/ranger", D10, setOf(Strength, Dexterity), byLevel(HALF_CASTER),
    weapons = ALL_WEAPONS, armor = ArmorTraining(setOf(LIGHT, MEDIUM), shields = true), spellcasting = Wisdom,
)
val SORCERER = characterClass(
    "srd52:class/sorcerer", D6, setOf(Constitution, Charisma), byLevel(FULL_CASTER), spellcasting = Charisma,
)
val WARLOCK = characterClass(
    "srd52:class/warlock", D8, setOf(Wisdom, Charisma), byLevel(PACT_MAGIC), pactMagic = true,
    armor = ArmorTraining(setOf(LIGHT), shields = false), spellcasting = Charisma,
)

val SOLDIER =
    Background(setOf(Strength, Dexterity, Constitution), setOf(Skill.Athletics, Skill.Intimidation), SAVAGE_ATTACKER)
val CRIMINAL =
    Background(setOf(Dexterity, Constitution, Intelligence), setOf(Skill.SleightOfHand, Skill.Stealth), ALERT)
val ACOLYTE = Background(setOf(Intelligence, Wisdom, Charisma), setOf(Skill.Insight, Skill.Religion), MAGIC_INITIATE)
val SAGE = Background(setOf(Constitution, Intelligence, Wisdom), setOf(Skill.Arcana, Skill.History), MAGIC_INITIATE)

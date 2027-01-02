package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.ability.Skill.Acrobatics
import com.yonatankarp.reroll.dnd.ability.Skill.AnimalHandling
import com.yonatankarp.reroll.dnd.ability.Skill.Arcana
import com.yonatankarp.reroll.dnd.ability.Skill.Athletics
import com.yonatankarp.reroll.dnd.ability.Skill.Deception
import com.yonatankarp.reroll.dnd.ability.Skill.History
import com.yonatankarp.reroll.dnd.ability.Skill.Insight
import com.yonatankarp.reroll.dnd.ability.Skill.Intimidation
import com.yonatankarp.reroll.dnd.ability.Skill.Investigation
import com.yonatankarp.reroll.dnd.ability.Skill.Medicine
import com.yonatankarp.reroll.dnd.ability.Skill.Nature
import com.yonatankarp.reroll.dnd.ability.Skill.Perception
import com.yonatankarp.reroll.dnd.ability.Skill.Performance
import com.yonatankarp.reroll.dnd.ability.Skill.Persuasion
import com.yonatankarp.reroll.dnd.ability.Skill.Religion
import com.yonatankarp.reroll.dnd.ability.Skill.SleightOfHand
import com.yonatankarp.reroll.dnd.ability.Skill.Stealth
import com.yonatankarp.reroll.dnd.ability.Skill.Survival
import com.yonatankarp.reroll.dnd.character.CharacterClass.HitDie.D10
import com.yonatankarp.reroll.dnd.character.CharacterClass.HitDie.D12
import com.yonatankarp.reroll.dnd.character.CharacterClass.HitDie.D6
import com.yonatankarp.reroll.dnd.character.CharacterClass.HitDie.D8
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.ArmorTraining
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.equipment.WeaponTraining
import com.yonatankarp.reroll.dnd.feature.ACTION_SURGE
import com.yonatankarp.reroll.dnd.feature.ALERT
import com.yonatankarp.reroll.dnd.feature.ARCANE_RECOVERY
import com.yonatankarp.reroll.dnd.feature.CHANNEL_DIVINITY
import com.yonatankarp.reroll.dnd.feature.CUNNING_ACTION
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.feature.DIVINE_ORDER
import com.yonatankarp.reroll.dnd.feature.FAVORED_ENEMY
import com.yonatankarp.reroll.dnd.feature.FONT_OF_MAGIC
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.INNATE_SORCERY
import com.yonatankarp.reroll.dnd.feature.MAGIC_INITIATE_CLERIC
import com.yonatankarp.reroll.dnd.feature.MAGIC_INITIATE_WIZARD
import com.yonatankarp.reroll.dnd.feature.RAGE
import com.yonatankarp.reroll.dnd.feature.RECKLESS_ATTACK
import com.yonatankarp.reroll.dnd.feature.SAVAGE_ATTACKER
import com.yonatankarp.reroll.dnd.feature.SECOND_WIND
import com.yonatankarp.reroll.dnd.feature.SNEAK_ATTACK
import com.yonatankarp.reroll.dnd.feature.SORCERY_INCARNATE
import com.yonatankarp.reroll.dnd.feature.STEADY_AIM
import com.yonatankarp.reroll.dnd.feature.TACTICAL_MIND
import com.yonatankarp.reroll.dnd.feature.TWO_WEAPON_FIGHTING
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.ACID_ARROW
import com.yonatankarp.reroll.dnd.spellcasting.AID
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.FULL_CASTER
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HALF_CASTER
import com.yonatankarp.reroll.dnd.spellcasting.HEALING_WORD
import com.yonatankarp.reroll.dnd.spellcasting.LESSER_RESTORATION
import com.yonatankarp.reroll.dnd.spellcasting.ListedSpell
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.PACT_MAGIC
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD_OF_FAITH
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.SpellSlots
import com.yonatankarp.reroll.kernel.content.ContentId

// Classes and backgrounds as a build reads them, transcribed from plugins/rules/srd52 (classes/*.yaml,
// backgrounds/core.yaml, with the feat each gives); the slot tables are the spellcasting fixtures'.

fun classId(text: String) = CharacterClass.Id(requireNotNull(ContentId.parse(text)))

/**
 * A class for a test: a d8, no saving throws, 20 levels without slots, simple weapons only, no armour, no
 * spellcasting, no features or scaling numbers, no choices, no primary abilities, no tools and no spellbook, unless the
 * test says otherwise.
 */
fun characterClass(
    id: String,
    hitDie: CharacterClass.HitDie = CharacterClass.HitDie.D8,
    savingThrows: Set<Ability> = emptySet(),
    levels: Map<Level, SpellSlots> = NO_SLOTS,
    pactMagic: Boolean = false,
    weapons: WeaponTraining = SIMPLE_WEAPONS,
    armor: ArmorTraining = NO_ARMOR,
    spellcasting: Ability? = null,
    grants: Map<Level, List<Feature>> = emptyMap(),
    scaling: Map<Level, Map<ScalingKey, Int>> = emptyMap(),
    choices: Map<Level, List<CharacterClass.Choice>> = emptyMap(),
    subclasses: List<Subclass> = emptyList(),
    spellList: List<ListedSpell> = emptyList(),
    primaryAbilities: List<Ability> = emptyList(),
    tools: List<ContentId> = emptyList(),
    spellbook: Map<Level, CharacterClass.Spellbook> = emptyMap(),
    focus: Item.Focus? = null,
) = CharacterClass(
    classId(id), hitDie, savingThrows, levels, pactMagic, weapons, armor, spellcasting, grants, scaling, choices,
    subclasses, spellList, primaryAbilities, tools, spellbook, focus,
)

private val SIMPLE_WEAPONS = WeaponTraining(setOf(Weapon.Category.Simple), null)
private val ALL_WEAPONS = WeaponTraining(setOf(Weapon.Category.Simple, Weapon.Category.Martial), null)
private val NO_ARMOR = ArmorTraining(emptySet(), shields = false)
private val LIGHT = Armor.Type.Light
private val MEDIUM = Armor.Type.Medium
private val HEAVY = Armor.Type.Heavy

private fun byLevel(rows: List<SpellSlots>) = rows.withIndex().associate { (index, row) -> Level.of(index + 1) to row }

private val NO_SLOTS = byLevel(List(20) { SpellSlots.None })

/** The Fighter's secondWind and actionSurge at each of its 20 levels. */
private val FIGHTER_SCALING = (1..20).associate { level ->
    val secondWind = when {
        level >= 10 -> 4
        level >= 4 -> 3
        else -> 2
    }
    val actionSurge = when {
        level >= 17 -> 2
        level >= 2 -> 1
        else -> null
    }
    Level.of(level) to listOfNotNull(
        ScalingKey.of("secondWind") to secondWind,
        actionSurge?.let { ScalingKey.of("actionSurge") to it },
    ).toMap()
}

/**
 * The Fighter, granting Second Wind at level 1, and Action Surge and Tactical Mind at level 2, and asking for its
 * subclass, the Champion, at level 3.
 */
val FIGHTER = characterClass(
    "srd52:class/fighter", D10, setOf(Strength, Constitution),
    weapons = ALL_WEAPONS, armor = ArmorTraining(setOf(LIGHT, MEDIUM, HEAVY), shields = true),
    grants = mapOf(Level.of(1) to listOf(SECOND_WIND), Level.of(2) to listOf(ACTION_SURGE, TACTICAL_MIND)),
    scaling = FIGHTER_SCALING,
    choices = mapOf(
        Level.of(1) to listOf(
            CharacterClass.Choice.Skills(
                2,
                listOf(Acrobatics, AnimalHandling, Athletics, History, Insight, Intimidation, Persuasion, Perception, Survival),
            ),
            CharacterClass.Choice.FightingStyle(listOf(DEFENSE, TWO_WEAPON_FIGHTING)),
            CharacterClass.Choice.WeaponMastery(3),
        ),
        Level.of(3) to listOf(CharacterClass.Choice.Subclass),
    ),
    subclasses = listOf(CHAMPION),
    primaryAbilities = listOf(Strength, Dexterity),
)

/**
 * The Barbarian at its first two levels, granting Rage, with 2 rages and 2 of rageDamage, and Reckless Attack at the
 * second, and asking for two skills and the mastery of two melee weapons.
 */
val BARBARIAN = characterClass(
    "srd52:class/barbarian", D12, setOf(Strength, Constitution),
    weapons = ALL_WEAPONS, armor = ArmorTraining(setOf(LIGHT, MEDIUM), shields = true),
    grants = mapOf(Level.of(1) to listOf(RAGE), Level.of(2) to listOf(RECKLESS_ATTACK)),
    scaling = mapOf(Level.of(1) to mapOf(ScalingKey.of("rages") to 2, ScalingKey.of("rageDamage") to 2)),
    choices = mapOf(
        Level.of(1) to listOf(
            CharacterClass.Choice.Skills(2, listOf(AnimalHandling, Athletics, Intimidation, Nature, Perception, Survival)),
            CharacterClass.Choice.WeaponMastery(2, melee = true),
        ),
    ),
    primaryAbilities = listOf(Strength),
)

/** The Rogue's sneakAttackD6 at each of its 20 levels: one more d6 every odd level. */
private val ROGUE_SCALING = (1..20).associate { level ->
    Level.of(level) to mapOf(ScalingKey.of("sneakAttackD6") to (level + 1) / 2)
}

/**
 * The Rogue, granting Sneak Attack at level 1, Cunning Action at level 2 and Steady Aim at level 3, and asking for its
 * subclass, the Thief, at level 3.
 */
val ROGUE = characterClass(
    "srd52:class/rogue", D8, setOf(Dexterity, Intelligence),
    weapons = WeaponTraining(
        setOf(Weapon.Category.Simple, Weapon.Category.Martial),
        setOf(Weapon.Property.Finesse, Weapon.Property.Light),
    ),
    armor = ArmorTraining(setOf(LIGHT), shields = false),
    grants = mapOf(
        Level.of(1) to listOf(SNEAK_ATTACK),
        Level.of(2) to listOf(CUNNING_ACTION),
        Level.of(3) to listOf(STEADY_AIM),
    ),
    scaling = ROGUE_SCALING,
    choices = mapOf(
        Level.of(1) to listOf(
            CharacterClass.Choice.Skills(
                4,
                listOf(
                    Acrobatics, Athletics, Deception, Insight, Intimidation, Investigation, Perception, Persuasion,
                    SleightOfHand, Stealth,
                ),
            ),
            CharacterClass.Choice.Expertise(
                2,
                listOf(
                    Acrobatics, AnimalHandling, Arcana, Athletics, Deception, History, Insight, Intimidation,
                    Investigation, Medicine, Nature, Perception, Performance, Persuasion, Religion, SleightOfHand,
                    Stealth, Survival,
                ),
            ),
            CharacterClass.Choice.WeaponMastery(2),
        ),
        Level.of(3) to listOf(CharacterClass.Choice.Subclass),
    ),
    subclasses = listOf(THIEF),
    primaryAbilities = listOf(Dexterity),
    tools = listOf(srdItem("thieves-tools")),
)

/** The Cleric's divineSpark and channelDivinity, at the levels its table names them. */
private val CLERIC_SCALING = (2..20).associate { level ->
    val channelDivinity = when {
        level >= 18 -> 4
        level >= 6 -> 3
        else -> 2
    }
    val divineSpark = mapOf(2 to 1, 7 to 2, 13 to 3, 18 to 4)[level]
    Level.of(level) to listOfNotNull(
        ScalingKey.of("channelDivinity") to channelDivinity,
        divineSpark?.let { ScalingKey.of("divineSpark") to it },
    ).toMap()
}

/**
 * The Cleric, granting Divine Order at level 1 and Channel Divinity at level 2, asking for a spell at level 2, and for
 * its subclass, the Life Domain, then a spell at level 3. Its list holds the cleric spells the rules play, in the
 * content's order, and it casts with a Holy Symbol. Spellcasting and the subclass feature play nothing.
 */
val CLERIC = characterClass(
    "srd52:class/cleric", D8, setOf(Wisdom, Charisma), byLevel(FULL_CASTER),
    armor = ArmorTraining(setOf(LIGHT, MEDIUM), shields = true), spellcasting = Wisdom,
    grants = mapOf(Level.of(1) to listOf(DIVINE_ORDER), Level.of(2) to listOf(CHANNEL_DIVINITY)),
    scaling = CLERIC_SCALING,
    choices = mapOf(
        Level.of(1) to listOf(
            CharacterClass.Choice.Skills(2, listOf(History, Insight, Medicine, Persuasion, Religion)),
            CharacterClass.Choice.Cantrips(3),
            CharacterClass.Choice.Spells(4),
            CharacterClass.Choice.Variant(DIVINE_ORDER),
        ),
        Level.of(2) to listOf(CharacterClass.Choice.Spells(1)),
        Level.of(3) to listOf(CharacterClass.Choice.Subclass, CharacterClass.Choice.Spells(1)),
    ),
    subclasses = listOf(LIFE_DOMAIN),
    spellList = listOf(AID, BLESS, CURE_WOUNDS, GUIDING_BOLT, HEALING_WORD, LESSER_RESTORATION, SACRED_FLAME, SHIELD_OF_FAITH),
    primaryAbilities = listOf(Wisdom),
    focus = Item.Focus.Holy,
)

/** Scholar's expertise: one of the wizard's studies it is proficient in. */
val SCHOLAR = CharacterClass.Choice.Expertise(
    1,
    listOf(Skill.Arcana, Skill.History, Skill.Investigation, Skill.Medicine, Skill.Nature, Skill.Religion),
    "scholar",
)

/** The Wizard's Prepared Spells column, levels 1 to 20. */
private val WIZARD_PREPARED = listOf(4, 5, 6, 7, 9, 10, 11, 12, 14, 15, 16, 16, 17, 18, 19, 21, 22, 23, 24, 25)

/** The Wizard's spellbook at each of its 20 levels: 6 spells at level 1 and 2 more a level, with its Prepared Spells. */
val WIZARD_SPELLBOOK = WIZARD_PREPARED.withIndex().associate { (index, prepared) ->
    Level.of(index + 1) to CharacterClass.Spellbook(4 + 2 * (index + 1), prepared)
}

/**
 * The Wizard, granting Arcane Recovery at level 1 and asking for six spells for its book, asking for Scholar's expertise
 * and two spells at level 2, and for its subclass, the Evoker, then two spells at level 3, and keeping its spellbook. Its list holds the wizard spells the rules
 * play, in the content's order, and it casts with an Arcane Focus. Ritual Adept, Scholar and the subclass feature play
 * nothing yet.
 */
val WIZARD = characterClass(
    "srd52:class/wizard", D6, setOf(Intelligence, Wisdom), byLevel(FULL_CASTER), spellcasting = Intelligence,
    grants = mapOf(Level.of(1) to listOf(ARCANE_RECOVERY)),
    choices = mapOf(
        Level.of(1) to listOf(
            CharacterClass.Choice.Skills(2, listOf(Arcana, History, Insight, Investigation, Medicine, Nature, Religion)),
            CharacterClass.Choice.Cantrips(3),
            CharacterClass.Choice.Spells(6),
        ),
        Level.of(2) to listOf(SCHOLAR, CharacterClass.Choice.Spells(2)),
        Level.of(3) to listOf(CharacterClass.Choice.Subclass, CharacterClass.Choice.Spells(2)),
    ),
    subclasses = listOf(EVOKER),
    spellList = listOf(ACID_ARROW, FIRE_BOLT, MAGE_ARMOR, MAGIC_MISSILE, RAY_OF_FROST, SHIELD, SLEEP),
    primaryAbilities = listOf(Intelligence),
    spellbook = WIZARD_SPELLBOOK,
    focus = Item.Focus.Arcane,
)

val PALADIN = characterClass(
    "srd52:class/paladin", D10, setOf(Wisdom, Charisma), byLevel(HALF_CASTER),
    weapons = ALL_WEAPONS, armor = ArmorTraining(setOf(LIGHT, MEDIUM, HEAVY), shields = true), spellcasting = Charisma,
)
val RANGER = characterClass(
    "srd52:class/ranger", D10, setOf(Strength, Dexterity), byLevel(HALF_CASTER),
    weapons = ALL_WEAPONS, armor = ArmorTraining(setOf(LIGHT, MEDIUM), shields = true), spellcasting = Wisdom,
)

/** The Ranger at its first level granting Favored Enemy, with 2 of favoredEnemy. */
val FAVORED_ENEMY_RANGER = characterClass(
    "srd52:class/ranger", D10, setOf(Strength, Dexterity), byLevel(HALF_CASTER),
    weapons = ALL_WEAPONS, armor = ArmorTraining(setOf(LIGHT, MEDIUM), shields = true), spellcasting = Wisdom,
    grants = mapOf(Level.of(1) to listOf(FAVORED_ENEMY)),
    scaling = mapOf(Level.of(1) to mapOf(ScalingKey.of("favoredEnemy") to 2)),
)
val SORCERER = characterClass(
    "srd52:class/sorcerer", D6, setOf(Constitution, Charisma), byLevel(FULL_CASTER), spellcasting = Charisma,
    grants = mapOf(
        Level.of(1) to listOf(INNATE_SORCERY), Level.of(2) to listOf(FONT_OF_MAGIC), Level.of(7) to listOf(SORCERY_INCARNATE),
    ),
)

/** A class granting Font of Magic and Sorcery Incarnate but not Innate Sorcery, as a book's feature lists could. */
val SORCERER_WITHOUT_INNATE_SORCERY = characterClass(
    "srd52:class/sorcerer-without-innate-sorcery", D6, setOf(Constitution, Charisma), byLevel(FULL_CASTER), spellcasting = Charisma,
    grants = mapOf(Level.of(2) to listOf(FONT_OF_MAGIC), Level.of(7) to listOf(SORCERY_INCARNATE)),
)
val WARLOCK = characterClass(
    "srd52:class/warlock", D8, setOf(Wisdom, Charisma), byLevel(PACT_MAGIC), pactMagic = true,
    armor = ArmorTraining(setOf(LIGHT), shields = false), spellcasting = Charisma,
)

val SOLDIER = Background(
    srdBackground("soldier"),
    setOf(Strength, Dexterity, Constitution), setOf(Skill.Athletics, Skill.Intimidation), SAVAGE_ATTACKER,
    srdItem("gaming-set"),
)
val CRIMINAL = Background(
    srdBackground("criminal"),
    setOf(Dexterity, Constitution, Intelligence), setOf(Skill.SleightOfHand, Skill.Stealth), ALERT,
    srdItem("thieves-tools"),
)
val ACOLYTE = Background(
    srdBackground("acolyte"),
    setOf(Intelligence, Wisdom, Charisma), setOf(Skill.Insight, Skill.Religion), MAGIC_INITIATE_CLERIC,
    srdItem("calligrapher-s-supplies"),
)
val SAGE = Background(
    srdBackground("sage"),
    setOf(Constitution, Intelligence, Wisdom), setOf(Skill.Arcana, Skill.History), MAGIC_INITIATE_WIZARD,
    srdItem("calligrapher-s-supplies"),
)

package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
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
import com.yonatankarp.reroll.dnd.ability.Skill.Perception
import com.yonatankarp.reroll.dnd.ability.Skill.Persuasion
import com.yonatankarp.reroll.dnd.ability.Skill.Stealth
import com.yonatankarp.reroll.dnd.ability.Skill.Survival
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CharacterBuild.LevelEntry
import com.yonatankarp.reroll.dnd.feature.ALERT
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.SAVAGE_ATTACKER
import com.yonatankarp.reroll.dnd.feature.THAUMATURGE
import com.yonatankarp.reroll.dnd.feature.TWO_WEAPON_FIGHTING
import com.yonatankarp.reroll.dnd.spellcasting.ACID_ARROW
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HEALING_WORD
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.Spell

// The four pregens of the SRD content, and the characters made by taking the first option everywhere. Each is the level
// 1 build with levels 2 and 3 spliced on. Only the answers a build reads are here: skills, expertise, ability
// increases, the fighter's Defense, the one feat whose features change a number, Alert for those who take it, which
// adds to Initiative, the rogue's Savage Attacker (its Versatile feat, as the fighter's comes from its background), the
// spells that make a spell attack, the weapons the fighter and the rogue master, and the fighter's Champion at level 3,
// whose Improved Critical lands Critical Hits on a 19 (the other subclasses change nothing a build derives). The
// cleric's and the wizard's level 2 and 3 spells are Shield of Faith, then Aid, and Comprehend Languages, then Acid
// Arrow; only Acid Arrow makes an attack.

/** The first [count] levels of [all]. */
private fun upTo(count: Int, all: List<LevelEntry>) = all.take(count)

private val FIGHTER_LEVEL_1 = level(
    FIGHTER, skills(Perception, Survival), feats(DEFENSE), weaponMastery("longsword", "shortbow", "dagger"),
    skills(Insight), feats(ALERT),
)

/** The fighter pregen at level 1, a human unless of [species], mastering the SRD weapons named [items] in place of its own. */
fun fighterPregenMastering(vararg items: String, species: Species = HUMAN) = buildOf(
    abilityScores(15, 13, 14, 8, 12, 10), SOLDIER, mapOf(Strength to 2, Constitution to 1),
    listOf(
        level(FIGHTER, skills(Perception, Survival), feats(DEFENSE), weaponMastery(*items), skills(Insight), feats(ALERT)),
    ),
    species = species,
)

fun fighterPregen(count: Int, species: Species = HUMAN) = buildOf(
    abilityScores(15, 13, 14, 8, 12, 10), SOLDIER, mapOf(Strength to 2, Constitution to 1),
    upTo(count, listOf(FIGHTER_LEVEL_1, level(FIGHTER), level(FIGHTER, subclass(CHAMPION)))),
    species = species,
)

/**
 * The fighter pregen's level 1, then [rogueLevels] Rogue levels, then Fighter levels up to [fighterLevels] in all,
 * answering [subclass] at its third.
 */
fun fighterPregenWith(subclass: Subclass, fighterLevels: Int, rogueLevels: Int = 0) = buildOf(
    abilityScores(15, 13, 14, 8, 12, 10), SOLDIER, mapOf(Strength to 2, Constitution to 1),
    listOf(FIGHTER_LEVEL_1) + levels(ROGUE, rogueLevels) +
        (2..fighterLevels).map { if (it == 3) level(FIGHTER, subclass(subclass)) else level(FIGHTER) },
)

/**
 * The fighter pregen's scores, species and background on a level 1 Barbarian, with Athletics and Intimidation, mastering
 * the longsword and the handaxe; then Barbarian levels up to [count], answering nothing else.
 */
fun barbarianFromTheFighter(count: Int = 1) = buildOf(
    abilityScores(15, 13, 14, 8, 12, 10), SOLDIER, mapOf(Strength to 2, Constitution to 1),
    listOf(level(BARBARIAN, skills(Athletics, Intimidation), weaponMastery("longsword", "handaxe"))) + levels(BARBARIAN, count - 1),
)

/**
 * The wizard pregen made a level 1 sorcerer: the same scores, species and background, Arcana and Insight, Fire Bolt and
 * Ray of Frost, and Magic Missile.
 */
fun sorcererFromTheWizard() = buildOf(
    wizardScores, SAGE, wizardIncrease,
    listOf(level(SORCERER, skills(Arcana, Insight), spells(FIRE_BOLT, RAY_OF_FROST), spells(MAGIC_MISSILE))),
)

/** The same sorcerer knowing [cantrip] (Ray of Frost) beside Fire Bolt, and Sleep beside Magic Missile. */
fun sorcererKnowingSleep(cantrip: Spell = RAY_OF_FROST) = buildOf(
    wizardScores, SAGE, wizardIncrease,
    listOf(level(SORCERER, skills(Arcana, Insight), spells(FIRE_BOLT, cantrip), spells(MAGIC_MISSILE, SLEEP))),
)

/** That sorcerer having learned Ray of Frost as a wizard, at a second level taken in that class, not as a sorcerer. */
fun sorcererThenWizard() = buildOf(
    wizardScores, SAGE, wizardIncrease,
    listOf(
        level(SORCERER, skills(Arcana, Insight), spells(FIRE_BOLT), spells(MAGIC_MISSILE)),
        level(WIZARD, spells(RAY_OF_FROST)),
    ),
)

/** That sorcerer at level 3, taking Draconic Sorcery at its third level. */
fun draconicSorcerer() = buildOf(
    wizardScores, SAGE, wizardIncrease,
    listOf(
        level(SORCERER, skills(Arcana, Insight), spells(FIRE_BOLT, RAY_OF_FROST), spells(MAGIC_MISSILE)),
        level(SORCERER),
        level(SORCERER, subclass(DRACONIC_SORCERY)),
    ),
)

/** That sorcerer at level 7, with Font of Magic from its second level and Sorcery Incarnate from its seventh. */
fun incarnateSorcerer() = buildOf(
    wizardScores, SAGE, wizardIncrease,
    listOf(level(SORCERER, skills(Arcana, Insight), spells(FIRE_BOLT, RAY_OF_FROST), spells(MAGIC_MISSILE))) + levels(SORCERER, 6),
)

/** That sorcerer at level 7 of a class granting Sorcery Incarnate without Innate Sorcery. */
fun incarnateWithoutInnateSorcery() = buildOf(
    wizardScores, SAGE, wizardIncrease,
    listOf(level(SORCERER_WITHOUT_INNATE_SORCERY, skills(Arcana, Insight), spells(FIRE_BOLT, RAY_OF_FROST), spells(MAGIC_MISSILE))) +
        levels(SORCERER_WITHOUT_INNATE_SORCERY, 6),
)

/** That sorcerer at level 1, taking [feat] at its sorcerer level. */
fun sorcererTaking(feat: Feat) = buildOf(
    wizardScores, SAGE, wizardIncrease,
    listOf(level(SORCERER, skills(Arcana, Insight), spells(FIRE_BOLT, RAY_OF_FROST), spells(MAGIC_MISSILE), feats(feat))),
)

/** That sorcerer at level 1, then three Cleric levels, taking the Life Domain at its third. */
fun sorcererThenLifeCleric() = buildOf(
    wizardScores, SAGE, wizardIncrease,
    listOf(
        level(SORCERER, skills(Arcana, Insight), spells(FIRE_BOLT, RAY_OF_FROST), spells(MAGIC_MISSILE)),
        level(CLERIC), level(CLERIC), level(CLERIC, subclass(LIFE_DOMAIN)),
    ),
)

/**
 * The same sorcerer as a tiefling of the infernal legacy: Fire Bolt comes from its legacy, Ray of Frost and Magic
 * Missile from its sorcerer level.
 */
fun infernalSorcerer() = buildOf(
    wizardScores, SAGE, wizardIncrease,
    listOf(level(SORCERER, lineage(INFERNAL_LEGACY), skills(Arcana, Insight), spells(RAY_OF_FROST), spells(MAGIC_MISSILE))),
    species = TIEFLING,
)

/** The wizard pregen's first level, then two Fighter levels, defending and mastering the dagger, the shortbow and the longsword. */
fun wizardThenFighter() = buildOf(
    wizardScores, SAGE, wizardIncrease,
    listOf(wizardFirstLevel, level(FIGHTER, feats(DEFENSE), weaponMastery("dagger", "shortbow", "longsword")), level(FIGHTER)),
)

/** The wizard pregen's first level, then a level taken in the Sorcerer, learning Fire Bolt as a sorcerer. */
fun wizardThenSorcerer() = buildOf(wizardScores, SAGE, wizardIncrease, listOf(wizardFirstLevel, level(SORCERER, spells(FIRE_BOLT))))

/** The rogue pregen at level 1, taking Two-Weapon Fighting besides. */
fun roguePregenFightingWithTwoWeapons() = buildOf(
    abilityScores(8, 15, 13, 12, 14, 10), CRIMINAL, mapOf(Dexterity to 2, Constitution to 1),
    listOf(
        level(
            ROGUE, skills(Perception, Acrobatics, Deception, Investigation), expertise(Stealth, Perception),
            weaponMastery("shortsword", "shortbow"), skills(Insight), feats(SAVAGE_ATTACKER), feats(TWO_WEAPON_FIGHTING),
        ),
    ),
)

private val ROGUE_LEVEL_1 = level(
    ROGUE,
    skills(Perception, Acrobatics, Deception, Investigation),
    expertise(Stealth, Perception),
    weaponMastery("shortsword", "shortbow"),
    skills(Insight),
    feats(SAVAGE_ATTACKER),
)

/** The rogue pregen at level 1 with the Soldier's background, raising Dexterity and Constitution. */
fun roguePregenAsSoldier() = buildOf(
    abilityScores(8, 15, 13, 12, 14, 10), SOLDIER, mapOf(Dexterity to 2, Constitution to 1), listOf(ROGUE_LEVEL_1),
)

fun roguePregen(count: Int) = buildOf(
    abilityScores(8, 15, 13, 12, 14, 10), CRIMINAL, mapOf(Dexterity to 2, Constitution to 1),
    upTo(count, listOf(ROGUE_LEVEL_1, level(ROGUE), level(ROGUE))),
)

/** The fighter pregen at level 1 with the Criminal's background, raising Dexterity and Constitution. */
fun fighterPregenAsCriminal() = buildOf(
    abilityScores(15, 13, 14, 8, 12, 10), CRIMINAL, mapOf(Dexterity to 2, Constitution to 1), listOf(FIGHTER_LEVEL_1),
)

/** The fighter pregen's first level, then three Rogue levels, answering the Thief at the third. */
fun fighterPregenAsThief() = buildOf(
    abilityScores(15, 13, 14, 8, 12, 10), SOLDIER, mapOf(Strength to 2, Constitution to 1),
    listOf(FIGHTER_LEVEL_1, level(ROGUE), level(ROGUE), level(ROGUE, subclass(THIEF))),
)

/** The fighter pregen's first level, then a Wizard level. */
fun fighterPregenThenWizard() = buildOf(
    abilityScores(15, 13, 14, 8, 12, 10), SOLDIER, mapOf(Strength to 2, Constitution to 1),
    listOf(FIGHTER_LEVEL_1, level(WIZARD)),
)

/** The rogue pregen at level 3, answering the Thief at its third Rogue level. */
fun thiefPregen() = buildOf(
    abilityScores(8, 15, 13, 12, 14, 10), CRIMINAL, mapOf(Dexterity to 2, Constitution to 1),
    listOf(ROGUE_LEVEL_1, level(ROGUE), level(ROGUE, subclass(THIEF))),
)

/**
 * The cleric pregen up to level 5, knowing the [cantrips] (Sacred Flame) and the [levelled] spells at level 1 (Bless,
 * Cure Wounds, Healing Word and [attack] for its levelled spell attack), and answering [order] (Thaumaturge) to Divine
 * Order, with a base Wisdom of [wisdom] (15) before the background's +2, and [domain] (none) at level 3; its other
 * cantrips, Thaumaturge's Spare the Dying among them, which don't play, are left out, and its later levels answer
 * nothing else.
 */
fun clericPregen(
    count: Int,
    attack: Spell = GUIDING_BOLT,
    levelled: List<Spell> = listOf(BLESS, CURE_WOUNDS, HEALING_WORD, attack),
    cantrips: List<Spell> = listOf(SACRED_FLAME),
    order: Feature.Variant = THAUMATURGE,
    wisdom: Int = 15,
    domain: Subclass? = null,
) = buildOf(
    abilityScores(13, 10, 14, 8, wisdom, 12), ACOLYTE, mapOf(Wisdom to 2, Charisma to 1),
    upTo(
        count,
        listOf(
            level(
                CLERIC, skills(Medicine, Persuasion), spells(*cantrips.toTypedArray()), spells(*levelled.toTypedArray()),
                variant(order), skills(Perception),
                feats(ALERT),
            ),
            level(CLERIC),
            level(CLERIC, *listOfNotNull(domain?.let(::subclass)).toTypedArray()),
            level(CLERIC),
            level(CLERIC),
        ),
    ),
)

/**
 * The cleric pregen's first two levels, then two Fighter levels, defending and mastering the mace, the shortbow and the
 * dagger: Channel Divinity's Divine Spark and the cleric's spells beside Action Surge.
 */
fun clericThenFighter() = buildOf(
    abilityScores(13, 10, 14, 8, 15, 12), ACOLYTE, mapOf(Wisdom to 2, Charisma to 1),
    clericPregen(2).built().levels + level(FIGHTER, feats(DEFENSE), weaponMastery("mace", "shortbow", "dagger")) + level(FIGHTER),
)

val wizardScores = abilityScores(8, 14, 13, 15, 12, 10)
val wizardIncrease = mapOf(Intelligence to 2, Constitution to 1)

/** The levelled spells the wizard pregen knows at level 1, in the order it answers them. */
val WIZARD_LEVELLED = listOf(MAGIC_MISSILE, SHIELD, SLEEP, MAGE_ARMOR)

/**
 * The wizard pregen's first level, knowing the [levelled] spells (Magic Missile, Shield, Sleep and Mage Armor) and the
 * [cantrips] (Fire Bolt and Ray of Frost).
 */
fun wizardFirstLevelKnowing(levelled: List<Spell> = WIZARD_LEVELLED, cantrips: List<Spell> = listOf(FIRE_BOLT, RAY_OF_FROST)) = level(
    WIZARD, skills(Investigation, Insight), spells(*cantrips.toTypedArray()), spells(*levelled.toTypedArray()), skills(Perception),
    feats(ALERT),
)

val wizardFirstLevel = wizardFirstLevelKnowing()

/**
 * The wizard pregen up to level 5, knowing Magic Missile, Shield, Sleep and Mage Armor at level 1, or the [levelled]
 * spells named. Level 4 takes the Ability Score Improvement's +2 Strength; its cantrip (Acid Splash, a save) and the
 * spells of levels 4 and 5, none of which plays yet, are left out.
 */
fun wizardPregen(count: Int, levelled: List<Spell> = WIZARD_LEVELLED, species: Species = HUMAN) = buildOf(
    wizardScores, SAGE, wizardIncrease,
    upTo(
        count,
        listOf(
            wizardFirstLevelKnowing(levelled),
            level(WIZARD, expertise(Arcana)),
            level(WIZARD, spells(ACID_ARROW)),
            level(WIZARD, increase(Strength to 2)),
            level(WIZARD),
        ),
    ),
    species = species,
)

/** The wizard pregen up to level 5, as [wizardPregen], answering [subclass] at its third level. */
fun wizardPregenWith(subclass: Subclass, count: Int) = buildOf(
    wizardScores, SAGE, wizardIncrease,
    upTo(
        count,
        listOf(
            wizardFirstLevel,
            level(WIZARD, expertise(Arcana)),
            level(WIZARD, spells(ACID_ARROW), subclass(subclass)),
            level(WIZARD, increase(Strength to 2)),
            level(WIZARD),
        ),
    ),
)

/** A character made by taking the first option everywhere: a Dragonborn Acolyte with the first standard array. */
fun created(levels: List<LevelEntry>) =
    buildOf(abilityScores(15, 14, 13, 12, 10, 8), ACOLYTE, mapOf(Intelligence to 2, Wisdom to 1), levels)

fun createdFighter(count: Int) =
    created(upTo(count, listOf(level(FIGHTER, skills(Acrobatics, AnimalHandling)), level(FIGHTER), level(FIGHTER))))

fun createdRogue(count: Int) = created(
    upTo(
        count,
        listOf(
            level(ROGUE, skills(Acrobatics, Athletics, Deception, Intimidation), skills(Acrobatics)),
            level(ROGUE),
            level(ROGUE),
        ),
    ),
)

fun createdCleric(count: Int) =
    created(upTo(count, listOf(level(CLERIC, skills(History, Medicine)), level(CLERIC), level(CLERIC))))

fun createdWizard(count: Int) =
    created(upTo(count, listOf(level(WIZARD, skills(Arcana, History)), level(WIZARD, skills(Arcana)), level(WIZARD))))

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

// The four pregens of plugins/rules/srd52/pregens/core.yaml, and the characters the TypeScript game makes by taking
// the first option everywhere. Each is the level 1 build with the later levels spliced on that tests/class-features.ts
// levelTo gives at 2 and 3. Only the answers a build reads are here (skills and ability increases); the subclass
// answer at level 3 changes nothing a build derives.

/** The first [count] levels of [all]. */
private fun upTo(count: Int, all: List<LevelEntry>) = all.take(count)

fun fighterPregen(count: Int) = buildOf(
    abilityScores(15, 13, 14, 8, 12, 10), SOLDIER, mapOf(Strength to 2, Constitution to 1),
    upTo(count, listOf(level(FIGHTER, skills(Perception, Survival), skills(Insight)), level(FIGHTER), level(FIGHTER))),
)

fun roguePregen(count: Int) = buildOf(
    abilityScores(8, 15, 13, 12, 14, 10), CRIMINAL, mapOf(Dexterity to 2, Constitution to 1),
    upTo(
        count,
        listOf(
            level(
                ROGUE,
                skills(Perception, Acrobatics, Deception, Investigation),
                skills(Stealth, Perception),
                skills(Insight),
            ),
            level(ROGUE),
            level(ROGUE),
        ),
    ),
)

fun clericPregen(count: Int) = buildOf(
    abilityScores(13, 10, 14, 8, 15, 12), ACOLYTE, mapOf(Wisdom to 2, Charisma to 1),
    upTo(count, listOf(level(CLERIC, skills(Medicine, Persuasion), skills(Perception)), level(CLERIC), level(CLERIC))),
)

fun wizardPregen(count: Int) = buildOf(
    abilityScores(8, 14, 13, 15, 12, 10), SAGE, mapOf(Intelligence to 2, Constitution to 1),
    upTo(
        count,
        listOf(
            level(WIZARD, skills(Investigation, Insight), skills(Perception)),
            level(WIZARD, skills(Arcana)),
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

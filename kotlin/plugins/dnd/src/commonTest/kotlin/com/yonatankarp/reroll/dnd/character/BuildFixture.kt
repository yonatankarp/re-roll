package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Answer
import com.yonatankarp.reroll.dnd.character.CharacterBuild.LevelEntry
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.SpellSlots

fun skills(vararg values: Skill) = Answer.Skills(values.toSet())

fun expertise(vararg values: Skill) = Answer.Expertise(values.toSet())

fun feats(vararg values: Feat) = Answer.Feats(values.toList())

fun increase(vararg amounts: Pair<Ability, Int>, cap: Answer.Abilities.Cap = Answer.Abilities.Cap.Twenty) =
    Answer.Abilities(amounts.toMap(), cap)

fun level(characterClass: CharacterClass, vararg answers: Answer) = LevelEntry(characterClass, answers.toList())

/** [count] levels of [characterClass] with no answers. */
fun levels(characterClass: CharacterClass, count: Int) = List(count) { level(characterClass) }

/** A build for a test: 10 in each score, a Soldier with no increase and one Fighter level, unless the test says so. */
fun buildOf(
    base: AbilityScores = abilityScores(),
    background: Background = SOLDIER,
    increase: Map<Ability, Int> = emptyMap(),
    levels: List<LevelEntry> = listOf(level(FIGHTER)),
) = CharacterBuild.of(base, background, increase, levels)

fun CharacterBuild.Result.built(): CharacterBuild = when (this) {
    is CharacterBuild.Result.Built -> build
    is CharacterBuild.Result.Refused -> error("Refused: $findings")
}

fun CharacterBuild.Result.findings(): List<CharacterBuild.Finding> = when (this) {
    is CharacterBuild.Result.Built -> emptyList()
    is CharacterBuild.Result.Refused -> findings
}

fun AbilityScores.values(): List<Int> = Ability.entries.map { this[it].value }

/** Everything a build derives, to compare whole. */
data class Derived(
    val abilities: List<Int>,
    val maxHp: Int,
    val spellSlots: SpellSlots,
    val classLevels: Map<CharacterClass.Id, Level>,
    val savingThrows: Set<Ability>,
    val skills: Set<Skill>,
)

fun CharacterBuild.derived() = Derived(abilities.values(), maxHp, spellSlots, classLevels, savingThrows, skills)

fun classLevels(vararg levels: Pair<CharacterClass, Int>) =
    levels.associate { (characterClass, level) -> characterClass.id to Level.of(level) }

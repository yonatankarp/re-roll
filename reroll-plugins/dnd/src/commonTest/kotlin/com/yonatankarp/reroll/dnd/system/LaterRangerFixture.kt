package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CRIMINAL
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.RANGER
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.spellcasting.HUNTERS_MARK
import com.yonatankarp.reroll.dnd.state.Actor

// What a Ranger's later levels and its Hunter subclass give, and the saves a Rogue's or a Monk's do, on characters of
// level 1 made up to have it.

private fun feature(name: String, title: String, passive: Passive) =
    Feature(featureId(name), title, listOf(passive), null, emptyList())

/** Colossus Slayer, the option of Hunter's Prey, picked. */
val COLOSSUS_SLAYER = feature("hunter-s-prey", "Hunter's Prey", Passive.WoundedFoeDamage(DiceExpression.of("1d8")))

val FOE_SLAYER = feature("foe-slayer", "Foe Slayer", Passive.MarkDice(HUNTERS_MARK.id, DiceExpression.of("1d10")))

val TIRELESS = feature("tireless", "Tireless", Passive.ShortRestEasesExhaustion)

val SLIPPERY_MIND = feature("slippery-mind", "Slippery Mind", Passive.SaveProficiency(setOf(Ability.Wisdom, Ability.Charisma)))

val DISCIPLINED_SURVIVOR = feature("disciplined-survivor", "Disciplined Survivor", Passive.SaveProficiency(Ability.entries.toSet()))

private fun aRangerBuiltWith(vararg features: Feature): CharacterBuild = buildOf(
    abilityScores(8, 15, 13, 10, 14, 12), CRIMINAL, mapOf(Ability.Dexterity to 2, Ability.Constitution to 1), levels(RANGER, 1),
    species = Species(srdSpecies("seasoned-orc"), 30, features.toList()),
).built()

/** [this] ranger with [features] besides its class's: a rapier of 1d8 and its Dexterity's 3. */
fun Actor.knowing(vararg features: Feature): Actor = copy(build = aRangerBuiltWith(*features))

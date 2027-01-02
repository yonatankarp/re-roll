package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.formula.Formula

// What a Fighter's later levels give, on fighters of few levels made up to have it: Studied Attacks (level 13), and the
// Champion's Heroic Warrior (level 10) and Survivor (level 18). Strength 16, Constitution 14.

private fun feature(name: String, title: String, vararg passives: Passive) =
    Feature(featureId(name), title, passives.toList(), null, emptyList())

val STUDIED_ATTACKS = feature("studied-attacks", "Studied Attacks", Passive.StudiedAttacks)

val HEROIC_WARRIOR = feature("heroic-warrior", "Heroic Warrior", Passive.TurnInspiration)

/** Advantage on Death Saving Throws, 18 and up a 20 on one, and 5 and the Constitution modifier regained while Bloodied. */
val SURVIVOR = feature(
    "survivor", "Survivor",
    Passive.DeathSaveAdvantage, Passive.DeathSaveTwenty(D20Face.of(18)),
    Passive.BloodiedHealing(Formula(5, listOf(Formula.Term.AbilityMod(Ability.Constitution)), null)),
)

/** A fighter of [level] with [features] besides its own: 12 Hit Points at level 1, 20 at level 2. */
fun aFighterKnowing(vararg features: Feature, level: Int = 1): CharacterBuild = buildOf(
    abilityScores(16, 12, 14, 10, 10, 10), levels = levels(FIGHTER, level),
    species = Species(srdSpecies("seasoned-human"), 30, features.toList()),
).built()

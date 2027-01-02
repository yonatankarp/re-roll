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
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.spellcasting.HUNTERS_MARK

// What a Ranger's later levels and its Hunter subclass give, and the saves a Rogue's or a Monk's do, on characters of
// level 1 made up to have it.

private fun feature(name: String, title: String, passive: Passive) =
    Feature(featureId(name), title, listOf(passive), null, emptyList())

/** Colossus Slayer, the option of Hunter's Prey, picked. */
val COLOSSUS_SLAYER = feature("hunter-s-prey", "Hunter's Prey", Passive.WoundedFoeDamage(DiceExpression.of("1d8")))

val FOE_SLAYER = feature("foe-slayer", "Foe Slayer", Passive.MarkDice(HUNTERS_MARK.id, DiceExpression.of("1d10")))

val TIRELESS = feature("tireless", "Tireless", Passive.ShortRestEasesExhaustion)

/** Tireless' Temporary Hit Points: 1d8 and the Wisdom modifier, 1 at least, as a Magic action, that many times between Long Rests. */
val TIRELESS_VIGOUR = Feature(
    featureId("tireless"), "Tireless", emptyList(),
    Feature.Uses(
        Pool.of("tireless"), Formula(0, listOf(Formula.Term.AbilityMod(Ability.Wisdom)), 1),
        mapOf(Rest.Long to Feature.Uses.Recharge.All),
    ),
    listOf(
        Feature.Activation(
            Feature.Activation.Cost.Action, Pool.of("tireless"),
            Feature.Activation.Effect.TempHp(
                Amount(
                    Amount.Rolled(DiceExpression.of("1d8"), null), Formula(0, listOf(Formula.Term.AbilityMod(Ability.Wisdom)), null), least = 1,
                ),
            ),
            null, Feature.Activation.Reach.Itself, magic = true,
        ),
    ),
)

val SLIPPERY_MIND = feature("slippery-mind", "Slippery Mind", Passive.SaveProficiency(setOf(Ability.Wisdom, Ability.Charisma)))

val DISCIPLINED_SURVIVOR = feature("disciplined-survivor", "Disciplined Survivor", Passive.SaveProficiency(Ability.entries.toSet()))

/** The ranger, proficient in Strength and Dexterity saves, with [features] besides its class's. */
fun aRangerBuiltWith(vararg features: Feature): CharacterBuild = buildOf(
    abilityScores(8, 15, 13, 10, 14, 12), CRIMINAL, mapOf(Ability.Dexterity to 2, Ability.Constitution to 1), levels(RANGER, 1),
    species = Species(srdSpecies("seasoned-orc"), 30, features.toList()),
).built()

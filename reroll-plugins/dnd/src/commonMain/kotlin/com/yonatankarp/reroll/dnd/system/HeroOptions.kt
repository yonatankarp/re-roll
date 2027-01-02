package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Invocation
import com.yonatankarp.reroll.dnd.character.Subclass
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.dnd.progression.Level

/**
 * Everything a character can pick or hold in every class, species and background of [rulebook], offered or not: the
 * classes' choices at every level and what their picks ask besides, the invocations, the feats (the backgrounds', the
 * species' origin feats, and the Fighting Styles and general feats a level asks), the species' lineages, the subclasses,
 * and every feature a character can hold. The first of each id is the one found.
 */
class HeroOptions internal constructor(rulebook: Rulebook) {
    /** Every choice a class's level asks, at every level. */
    val choices: List<CharacterClass.Choice> =
        rulebook.everyClass.flatMap { characterClass -> (1..LEVELS).flatMap { characterClass.choicesAt(Level.of(it)) } }

    private val originChoices: List<OriginChoice> = rulebook.everySpecies.flatMap { it.choices }

    /** Every invocation a class's choice offers. */
    val invocations: List<Invocation> = choices.flatMap { choice ->
        when (choice) {
            is CharacterClass.Choice.Invocations -> choice.from
            CharacterClass.Choice.Subclass, is CharacterClass.Choice.Cantrips, is CharacterClass.Choice.Spells,
            is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise, is CharacterClass.Choice.WeaponMastery,
            is CharacterClass.Choice.FightingStyle, is CharacterClass.Choice.Variant, is CharacterClass.Choice.SpellsFrom, is CharacterClass.Choice.GeneralFeat, is CharacterClass.Choice.AbilityIncrease,
            -> emptyList()
        }
    }

    /** What the picks of the choices ask besides: the invocations' and the variants'. */
    val thenAsked: List<CharacterClass.Choice> = invocations.flatMap { it.asks } + choices.flatMap { choice ->
        when (choice) {
            is CharacterClass.Choice.Variant -> choice.asks.values.flatten()
            CharacterClass.Choice.Subclass, is CharacterClass.Choice.Cantrips, is CharacterClass.Choice.Spells,
            is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise, is CharacterClass.Choice.WeaponMastery,
            is CharacterClass.Choice.FightingStyle, is CharacterClass.Choice.Invocations,
            is CharacterClass.Choice.SpellsFrom, is CharacterClass.Choice.GeneralFeat, is CharacterClass.Choice.AbilityIncrease,
            -> emptyList()
        }
    }

    /** Every class's subclasses. */
    val subclasses: List<Subclass> = rulebook.everyClass.flatMap { it.subclasses }

    /** Every feat a character can take. */
    val feats: List<Feat> = rulebook.everyBackground.mapNotNull { it.feat } + originChoices.flatMap { choice ->
        when (choice) {
            is OriginChoice.Feat -> choice.feats
            is OriginChoice.Skills, is OriginChoice.Lineage, is OriginChoice.SpellAbility -> emptyList()
        }
    } + (choices + thenAsked).flatMap { choice ->
        when (choice) {
            is CharacterClass.Choice.FightingStyle -> choice.feats
            is CharacterClass.Choice.GeneralFeat -> choice.feats
            CharacterClass.Choice.Subclass, is CharacterClass.Choice.Cantrips, is CharacterClass.Choice.Spells,
            is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise,
            is CharacterClass.Choice.WeaponMastery, is CharacterClass.Choice.Variant,
            is CharacterClass.Choice.Invocations, is CharacterClass.Choice.SpellsFrom, is CharacterClass.Choice.AbilityIncrease,
            -> emptyList()
        }
    }

    /** Every lineage a species offers. */
    val lineages: List<Feature> = originChoices.flatMap { choice ->
        when (choice) {
            is OriginChoice.Lineage -> choice.lineages
            is OriginChoice.Skills, is OriginChoice.Feat, is OriginChoice.SpellAbility -> emptyList()
        }
    }

    // Every feature a character can hold: the species' traits and lineages, the classes' and subclasses' at every level,
    // the feats' and the invocations'.
    private val features: List<Feature> = rulebook.everySpecies.flatMap { it.traits } + lineages +
        rulebook.everyClass.flatMap { characterClass -> (1..LEVELS).flatMap { characterClass.grantsAt(Level.of(it)) } } +
        subclasses.flatMap { it.featuresTo(Level.of(LEVELS)) } + feats.mapNotNull { it.grant } + invocations.map { it.feature }

    /** The feature under [id], among those a character can hold. */
    fun feature(id: Feature.Id): Feature? = features.find { it.id == id }

    private companion object {
        const val LEVELS = 20
    }
}

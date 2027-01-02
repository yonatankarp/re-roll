package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Invocation
import com.yonatankarp.reroll.dnd.character.Subclass
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.ListedSpell
import com.yonatankarp.reroll.dnd.system.Rulebook

/**
 * Everything a character's answers can pick in every class, species and background of the [rulebook], offered or not,
 * found by the id a save names it by: the classes' spells, those learned for the story too, and those the invocations
 * and variants ask for, subclasses, Fighting Styles, the classes' and those variants ask for, the general feats a level asks, features with variants
 * and invocations, the species' lineages and origin feats, and the backgrounds' feats. The first of each id is the one
 * found.
 */
internal class Picked(rulebook: Rulebook) {
    private val choices: List<CharacterClass.Choice> =
        rulebook.everyClass.flatMap { characterClass -> (1..LEVELS).flatMap { characterClass.choicesAt(Level.of(it)) } }

    private val originChoices: List<OriginChoice> = rulebook.everySpecies.flatMap { it.choices }

    private val invocations: List<Invocation> = choices.flatMap { choice ->
        when (choice) {
            is CharacterClass.Choice.Invocations -> choice.from
            CharacterClass.Choice.Subclass, is CharacterClass.Choice.Cantrips, is CharacterClass.Choice.Spells,
            is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise, is CharacterClass.Choice.WeaponMastery,
            is CharacterClass.Choice.FightingStyle, is CharacterClass.Choice.Variant, is CharacterClass.Choice.SpellsFrom, is CharacterClass.Choice.GeneralFeat, is CharacterClass.Choice.AbilityIncrease,
            -> emptyList()
        }
    }

    // What the picks of these choices ask besides: the invocations' and the variants'.
    private val thenAsked: List<CharacterClass.Choice> = invocations.flatMap { it.asks } + choices.flatMap { choice ->
        when (choice) {
            is CharacterClass.Choice.Variant -> choice.asks.values.flatten()
            CharacterClass.Choice.Subclass, is CharacterClass.Choice.Cantrips, is CharacterClass.Choice.Spells,
            is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise, is CharacterClass.Choice.WeaponMastery,
            is CharacterClass.Choice.FightingStyle, is CharacterClass.Choice.Invocations,
            is CharacterClass.Choice.SpellsFrom, is CharacterClass.Choice.GeneralFeat, is CharacterClass.Choice.AbilityIncrease,
            -> emptyList()
        }
    }

    private val spells: List<ListedSpell> = rulebook.everyClass.flatMap { it.spellList } + thenAsked.flatMap { choice ->
        when (choice) {
            is CharacterClass.Choice.SpellsFrom -> choice.from
            CharacterClass.Choice.Subclass, is CharacterClass.Choice.Cantrips, is CharacterClass.Choice.Spells,
            is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise, is CharacterClass.Choice.WeaponMastery,
            is CharacterClass.Choice.FightingStyle, is CharacterClass.Choice.Variant,
            is CharacterClass.Choice.Invocations, is CharacterClass.Choice.GeneralFeat, is CharacterClass.Choice.AbilityIncrease,
            -> emptyList()
        }
    }

    private val subclasses: List<Subclass> = rulebook.everyClass.flatMap { it.subclasses }

    private val feats: List<Feat> = rulebook.everyBackground.mapNotNull { it.feat } + originChoices.flatMap { choice ->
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

    private val varied: List<CharacterClass.Choice.Variant> = choices.mapNotNull { choice ->
        when (choice) {
            is CharacterClass.Choice.Variant -> choice
            CharacterClass.Choice.Subclass, is CharacterClass.Choice.Cantrips, is CharacterClass.Choice.Spells,
            is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise,
            is CharacterClass.Choice.WeaponMastery, is CharacterClass.Choice.FightingStyle,
            is CharacterClass.Choice.Invocations, is CharacterClass.Choice.SpellsFrom, is CharacterClass.Choice.GeneralFeat,
            is CharacterClass.Choice.AbilityIncrease,
            -> null
        }
    }

    private val lineages: List<Feature> = originChoices.flatMap { choice ->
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

    fun spell(text: String): ListedSpell? = spells.find { it.id.toString() == text }

    /** The feature [text] names, among those a character can hold. */
    fun feature(text: String): Feature? = features.find { it.id.toString() == text }

    fun subclass(text: String): Subclass? = subclasses.find { it.id.toString() == text }

    fun feat(text: String): Feat? = feats.find { it.id.toString() == text }

    fun lineage(text: String): Feature? = lineages.find { it.id.toString() == text }

    /** The class's choice of a variant of the feature [text] names, with what each variant asks. */
    fun varied(text: String): CharacterClass.Choice.Variant? = varied.find { it.feature.id.toString() == text }

    /** The feature [variant] is one of. */
    fun featureOf(variant: Feature.Variant): Feature? =
        varied.find { choice -> choice.feature.variants.any { it === variant } }?.feature

    /** The variant of the feature [feature] names whose id is [text], or for a save written before ids were, its name. */
    fun variant(feature: String, text: String): Feature.Variant? =
        varied(feature)?.feature?.variants?.let { variants -> variants.find { it.id == text } ?: variants.find { it.name == text } }

    /** The invocation whose feature [text] names. */
    fun invocation(text: String): Invocation? = invocations.find { it.feature.id.toString() == text }

    private companion object {
        const val LEVELS = 20
    }
}

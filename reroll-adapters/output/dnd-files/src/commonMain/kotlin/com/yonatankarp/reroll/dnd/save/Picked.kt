package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Invocation
import com.yonatankarp.reroll.dnd.character.Subclass
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.spellcasting.ListedSpell
import com.yonatankarp.reroll.dnd.system.Rulebook

/**
 * Everything a character's answers can pick in every class, species and background of the [rulebook], offered or not,
 * found by the id a save names it by: the classes' spells, those learned for the story too, and those the invocations
 * and variants ask for, subclasses, Fighting Styles, the classes' and those variants ask for, the general feats a level asks, features with variants
 * and invocations, the species' lineages and origin feats, and the backgrounds' feats, as the rules list them
 * ([Rulebook.heroOptions]). The first of each id is the one found.
 */
internal class Picked(private val rulebook: Rulebook) {
    private val options = rulebook.heroOptions

    private val spells: List<ListedSpell> = rulebook.everyClass.flatMap { it.spellList } + options.thenAsked.flatMap { choice ->
        when (choice) {
            is CharacterClass.Choice.SpellsFrom -> choice.from
            CharacterClass.Choice.Subclass, is CharacterClass.Choice.Cantrips, is CharacterClass.Choice.Spells,
            is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise, is CharacterClass.Choice.WeaponMastery,
            is CharacterClass.Choice.FightingStyle, is CharacterClass.Choice.Variant,
            is CharacterClass.Choice.Invocations, is CharacterClass.Choice.GeneralFeat, is CharacterClass.Choice.AbilityIncrease,
            -> emptyList()
        }
    }

    private val varied: List<CharacterClass.Choice.Variant> = options.choices.mapNotNull { choice ->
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

    fun spell(text: String): ListedSpell? = spells.find { it.id.toString() == text }

    /** The feature [text] names, among those a character can hold. */
    fun feature(text: String): Feature? = featureId(text)?.let(rulebook::feature)

    fun subclass(text: String): Subclass? = options.subclasses.find { it.id.toString() == text }

    fun feat(text: String): Feat? = options.feats.find { it.id.toString() == text }

    fun lineage(text: String): Feature? = options.lineages.find { it.id.toString() == text }

    /** The class's choice of a variant of the feature [text] names, with what each variant asks. */
    fun varied(text: String): CharacterClass.Choice.Variant? = varied.find { it.feature.id.toString() == text }

    /** The feature [variant] is one of. */
    fun featureOf(variant: Feature.Variant): Feature? =
        varied.find { choice -> choice.feature.variants.any { it === variant } }?.feature

    /** The variant of the feature [feature] names whose id is [text], or for a save written before ids were, its name. */
    fun variant(feature: String, text: String): Feature.Variant? =
        varied(feature)?.feature?.variants?.let { variants -> variants.find { it.id == text } ?: variants.find { it.name == text } }

    /** The invocation whose feature [text] names. */
    fun invocation(text: String): Invocation? = options.invocations.find { it.feature.id.toString() == text }
}

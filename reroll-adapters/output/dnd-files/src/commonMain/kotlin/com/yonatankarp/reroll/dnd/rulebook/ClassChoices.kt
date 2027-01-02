package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Invocation
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.yaml.ClassEntry
import com.yonatankarp.reroll.dnd.yaml.FeatEntry
import com.yonatankarp.reroll.dnd.yaml.FeatureEntry
import com.yonatankarp.reroll.dnd.yaml.SpellChoice
import com.yonatankarp.reroll.dnd.yaml.SpellEntry
import com.yonatankarp.reroll.dnd.yaml.VariantChoice

private val WEAPON_MASTERY = ScalingKey.of("weaponMastery")
private val CANTRIPS = ScalingKey.of("cantrips")
internal val PREPARED_SPELLS = ScalingKey.of("preparedSpells")

/** The size of a class's spellbook at a level, as the Wizard's; a class whose levels give it keeps a spellbook. */
internal val SPELLBOOK = ScalingKey.of("spellbook")

/**
 * What reaching [level] of the class [entry] asks: the choices its file states, then what the level's grants and table
 * ask besides, each unless the level states a choice of the same id, in this order: any two skills at the first level,
 * its subclass, a Fighting Style feat, a general feat for Ability Score Improvement, the weapons it masters more of, the Eldritch Invocations it takes more of, the
 * cantrips and the spells it learns more of, the spells only once it has a slot, and for a class that keeps a spellbook
 * as many as the book grows by rather than its prepared spells, and which variant of each feature
 * granted there that has some and follows no other's pick, with what picking each asks: spells, or a Fighting Style feat.
 */
internal fun choicesOf(entry: ClassEntry, level: ClassEntry.AtLevel, shelf: Shelf, feats: Feats): List<CharacterClass.Choice> {
    val before = entry.levels.find { it.level.value == level.level.value - 1 }?.scaling.orEmpty()
    fun gained(key: ScalingKey) = maxOf(0, (level.scaling[key] ?: 0) - (before[key] ?: 0))
    val inferred = buildList<Pair<String, CharacterClass.Choice>> {
        if (level.level == Level.of(1)) add("skills" to CharacterClass.Choice.Skills(2, Skill.entries))
        for (grant in level.grants) {
            val styled = shelf.features[grant]?.variants.orEmpty().isNotEmpty()
            when {
                grant.name.endsWith("subclass") -> add("subclass" to CharacterClass.Choice.Subclass)
                grant.name.endsWith("fighting-style") && !styled ->
                    add(CharacterClass.Choice.FightingStyle.ID to CharacterClass.Choice.FightingStyle(feats.ofCategory(FeatEntry.Category.FightingStyle)))
                // shortcut: only General feats are offered, not the Origin feats or a Fighter's, Paladin's or Ranger's
                // Fighting Style feats the feature also allows; upgrade once a level asks what those feats ask as taken.
                grant.name.endsWith(ABILITY_SCORE_IMPROVEMENT) ->
                    add("feat" to CharacterClass.Choice.GeneralFeat(feats.ofCategory(FeatEntry.Category.General)))
            }
        }
        if (gained(WEAPON_MASTERY) > 0) add("weapon-mastery" to CharacterClass.Choice.WeaponMastery(gained(WEAPON_MASTERY)))
        for (key in level.scaling.keys) {
            if (!INVOCATIONS.containsMatchIn(key.toString()) || gained(key) == 0) continue
            val from = shelf.invocationsOf(entry)
            if (from.isNotEmpty()) add(key.toString().kebab() to CharacterClass.Choice.Invocations(gained(key), from))
        }
        if (gained(CANTRIPS) > 0) add("cantrips" to CharacterClass.Choice.Cantrips(gained(CANTRIPS)))
        val learned = if (entry.levels.any { SPELLBOOK in it.scaling }) gained(SPELLBOOK) else gained(PREPARED_SPELLS)
        if (learned > 0 && level.slots.levelsLeft { 0 }.isNotEmpty()) {
            add("spells" to CharacterClass.Choice.Spells(learned))
        }
        for (grant in level.grants) {
            val feature = shelf.features[grant] ?: continue
            if (feature.variants.isNotEmpty() && feature.follows == null) {
                val made = shelf.feature(grant, entry.id) ?: continue
                add("variant:$grant" to CharacterClass.Choice.Variant(made, shelf.variantAsks(feature, "variant:$grant", feats)))
            }
        }
    }
    return level.choices + inferred.filter { (id, _) -> id !in level.stated }.map { (_, choice) -> choice }
}

// The feature that gives a general feat, as the Fighter's at level 4, under its own name or a class's (bard-ability-score-improvement).
// shortcut: level 19's Epic Boon asks nothing yet and stays text; upgrade with epic boons and their 30 cap.
private const val ABILITY_SCORE_IMPROVEMENT = "ability-score-improvement"

private val INVOCATIONS = Regex("invocations", RegexOption.IGNORE_CASE)

// A scaling key as a choice's id: each capital a dash and the letter in lower case, as eldritch-invocations.
private fun String.kebab(): String = replace(Regex("[A-Z]")) { "-${it.value.lowercase()}" }

/**
 * The Eldritch Invocations a character of the class [entry] may take: the features of its plugin named for it, as
 * `warlock-agonizing-blast`, that none of its levels or its subclasses' grant, in the content's order, but its own list
 * of options.
 */
private fun Shelf.invocationsOf(entry: ClassEntry): List<Invocation> {
    val granted = entry.levels.flatMap { it.grants }.toSet() +
        subclasses.values.filter { it.characterClass == entry.id }.flatMap { it.grants.values.flatten() }
    return features.values
        .filter { option ->
            option.id.plugin == entry.id.plugin && option.id.kind == FEATURE && option.id.name.startsWith("${entry.id.name}-") &&
                option.id !in granted && !option.id.name.endsWith("-options")
        }
        .mapNotNull { option ->
            feature(option.id, entry.id)?.let { feature ->
                val asks = option.asks.map { spellsFrom(it, "eldritch-invocations:${option.id}-${it.id}") }
                Invocation(feature, option.prerequisite, option.tells, asks)
            }
        }
}

// What picking each of [read]'s variants asks, where it asks anything, in the order written, each choice told apart by
// [key] and its ids: spells, or a Fighting Style feat of those [feats] the rules play.
private fun Shelf.variantAsks(read: FeatureEntry, key: String, feats: Feats): Map<Feature.Variant, List<CharacterClass.Choice>> =
    read.variants.mapNotNull { (id, variant) ->
        read.variantAsks[id]?.takeIf { it.isNotEmpty() }?.let { asks ->
            variant to asks.map { ask ->
                val asked = "$key:$id-${ask.id}"
                when (ask) {
                    is SpellChoice -> spellsFrom(ask, asked)
                    is VariantChoice.FightingStyle ->
                        CharacterClass.Choice.FightingStyle(feats.ofCategory(FeatEntry.Category.FightingStyle), asked)
                }
            }
        }
    }.toMap()

/**
 * The spells [choice] asks for, as [id]: of its class's list, or of every spell, the first of each name, in the
 * content's order, cantrips or of levels 1 to its highest, those with the Ritual tag only where it says so.
 */
private fun Shelf.spellsFrom(choice: SpellChoice, id: String): CharacterClass.Choice.SpellsFrom {
    val fits = { spell: SpellEntry ->
        (choice.list == null || choice.list in spell.classes) && (!choice.ritual || spell.ritual) &&
            if (choice.most.isCantrip) spell.level.isCantrip else !spell.level.isCantrip && spell.level <= choice.most
    }
    val from = spells.values.filter(fits).map { it.name to it }.firstOfEachName().mapNotNull { listedSpell(it.id) }
    return CharacterClass.Choice.SpellsFrom(id, choice.count, from)
}

private const val FEATURE = "feature"

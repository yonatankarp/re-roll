package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

// A background adds 1 or 2 to an ability.
private const val LEAST_INCREASE = 1
private const val MOST_INCREASE = 2

/**
 * A pregen read from its file: its name, the hero it is played as, its build and its equipment by id. Its build's
 * picks are read as [ANSWER] reads them.
 */
internal fun readPregen(item: Yaml): Decoded<PregenEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    val hero = optional("hero", Values.words)
    val build = required("build", BUILD)
    val equipment = required("equipment", Values.list(Values.contentId))
    if (id != null && name != null && build != null && equipment != null) {
        PregenEntry(
            id, replaces, library, name, hero, build.base, build.species, build.background, build.increase, build.levels, equipment,
        )
    } else {
        null
    }
}

// A build as its file holds it, before its pieces are found among the run's content.
private class Build(
    val base: AbilityScores,
    val species: ContentId,
    val background: ContentId,
    val increase: Map<Ability, Int>,
    val levels: List<PregenEntry.Level>,
)

private val BUILD: Reads<Build> = Keys.map {
    val base = required("baseAbilities", ABILITY_SCORES)
    val species = required("speciesId", Values.contentId)
    val background = required("backgroundId", Values.contentId)
    val increase = required("backgroundIncrease", INCREASE)
    val levels = required("levels", Values.list(LEVEL, atLeastOne = true))
    if (base != null && species != null && background != null && increase != null && levels != null) {
        Build(base, species, background, increase, levels)
    } else {
        null
    }
}

// What a background adds to each ability it names, 1 or 2.
private val INCREASE: Reads<Map<Ability, Int>> = Keys.map {
    Words.abilities.mapNotNull { (word, ability) ->
        optional(word, Values.whole(least = LEAST_INCREASE, most = MOST_INCREASE))?.let { ability to it }
    }.toMap()
}

private val LEVEL: Reads<PregenEntry.Level> = Keys.map {
    val characterClass = required("classId", Values.contentId)
    val hitPointGain = required("hitPointGain", Values.whole(least = 1))
    val answers = optional("answers", Values.list(ANSWER)).orEmpty()
    val named = namedByTold(written("answers"))
    if (toolWords(written("answers")).isNotEmpty()) refuse("answers", Problem.NotContentId)
    if (characterClass != null && hitPointGain != null) PregenEntry.Level(characterClass, hitPointGain, answers, named) else null
}

// The ids every pick of [answers] names, played or not, a pick left out for a key not played yet among them: all but
// the skills, which are words, and a variant, whose values name the feature's variants.
private fun namedByTold(answers: Yaml?): List<ContentId> =
    valuesOf(answers) { it !in NAMING_NOTHING }.mapNotNull(ContentId::parse)

// The tools [answers] picks by anything but an id: a tool is named by its id.
private fun toolWords(answers: Yaml?): List<String> = valuesOf(answers) { it == "tools" }.filter { ContentId.parse(it) == null }

// The values written in the picks of [answers] whose kind is [taken].
private fun valuesOf(answers: Yaml?, taken: (String?) -> Boolean): List<String> =
    (answers as? Yaml.Sequence)?.items.orEmpty().mapNotNull { it as? Yaml.Mapping }
        .filter { taken((it["kind"] as? Yaml.Text)?.text) }
        .flatMap { pick -> (pick["values"] as? Yaml.Sequence)?.items.orEmpty().mapNotNull { (it as? Yaml.Text)?.text } }

private val NAMING_NOTHING = setOf("skills", "variant")

/**
 * What a build picked at a level, by its `kind`: skills, with expertise or not, spells, feats, weapons to master, and
 * one variant of a feature. Who asked for a pick, a bonus or ability that came with it, expertise offered in place of
 * a skill, a free casting, more than one variant, and every other kind of pick are not played yet; such a pick is told
 * and left out.
 */
internal val ANSWER: Reads<PregenEntry.Answer> = kinded(
    mapOf(
        "skills" to { skills() },
        "spells" to {
            val spells = required("values", Values.list(Values.contentId))
            notPlayed("freeCast", "feat", "ability")
            spells?.let { PregenEntry.Answer.Spells(it) }?.takeIf { allPlayed }
        },
        "feats" to { required("values", Values.list(Values.contentId))?.let { PregenEntry.Answer.Feats(it) } },
        "weaponMastery" to {
            val weapons = required("values", Values.list(Values.contentId))
            notPlayed("feat")
            weapons?.let { PregenEntry.Answer.WeaponMastery(it.toSet()) }?.takeIf { allPlayed }
        },
        "variant" to { variant() },
    ),
    setOf("features", "weapons", "tools", "subclass", "abilities", "spellAbility"),
)

private fun Keys.skills(): PregenEntry.Answer? {
    val skills = required("values", Values.list(Values.oneOf(Words.skills)))?.toSet()
    val expertise = optional("expertise", Values.trueOrFalse)
    if (expertise == false) refuse("expertise", Problem.NotOneOf(listOf("true")))
    notPlayed("orExpertise", "feat", "bonus")
    return when {
        skills == null || expertise == false || !allPlayed -> null
        expertise == true -> PregenEntry.Answer.Expertise(skills)
        else -> PregenEntry.Answer.Skills(skills)
    }
}

private fun Keys.variant(): PregenEntry.Answer? {
    val feature = required("feature", Values.contentId)
    val variants = required("values", Values.list(Values.words, atLeastOne = true))
    if (variants != null && variants.size > 1) tellAt("values", "values")
    val variant = variants?.singleOrNull()
    return if (feature != null && variant != null) PregenEntry.Answer.Variant(feature, variant) else null
}

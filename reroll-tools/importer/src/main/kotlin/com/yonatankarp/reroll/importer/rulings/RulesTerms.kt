package com.yonatankarp.reroll.importer.rulings

import com.yonatankarp.reroll.yaml.library.Entity
import com.yonatankarp.reroll.yaml.library.EntityIndex
import com.yonatankarp.reroll.yaml.library.singular
import com.yonatankarp.reroll.yaml.library.slug

/**
 * What a system's rules glossary tells the finder: more rules terms' names by slug ([terms], "quiet"), the lore kinds
 * that are rules terms, unlike a family ([kinds], every lore kind when null), the kinds a book names in one lower-case
 * word, as "blinded" ([lower], none when null), and the rules terms of other kinds one lower-case word names too, by
 * singular slug, words that are rarely plain English, as "concentration" ([words]).
 */
data class RulesTerms(
    val terms: Set<String> = emptySet(),
    val kinds: Set<String>? = null,
    val lower: Set<String>? = null,
    val words: Set<String> = emptySet(),
)

/** Whether [entity] is a rules term: lore of one of the glossary's kinds. */
internal fun RulesTerms.isTerm(entity: Entity): Boolean = entity.lore && (kinds?.contains(entity.kind) ?: true)

/** The rules terms an [edition]'s books have glossary entities for, by singular slug, as "hit-point". */
internal fun RulesTerms.termNames(index: EntityIndex, edition: String): Set<String> =
    index.byId.values.filter { isTerm(it) && it.edition == edition }.mapTo(mutableSetOf()) { singular(slug(it.name)) }

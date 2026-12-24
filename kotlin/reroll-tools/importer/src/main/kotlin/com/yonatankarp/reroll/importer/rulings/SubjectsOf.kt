package com.yonatankarp.reroll.importer.rulings

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.yaml.library.Entity
import com.yonatankarp.reroll.yaml.library.EntityIndex
import com.yonatankarp.reroll.yaml.library.Verdict
import com.yonatankarp.reroll.yaml.library.singular
import com.yonatankarp.reroll.yaml.library.slug

// The kinds a section of questions is about (a class, a feat), unlike a feature that shares a section's name ("Spellwork").
private val SECTIONS = setOf("class", "subclass", "feat", "species", "background")
private val PAGE = JsRegex("""\s*\([^)]*\)$""")
private val LABEL = JsRegex("""\s*\[[^\]]*\]$""")

/**
 * What the ruling at [at] of a ruling book's [verdicts] (in reading order) rules on, the book playing [edition]. An
 * erratum names its entry, inside the book its top heading names ([bookOf] tells which); a question rules on the
 * entity its section is about, and on those it [mentions].
 */
fun subjectsOf(
    verdicts: List<Verdict>,
    at: Int,
    edition: String,
    index: EntityIndex,
    bookOf: (String) -> TopHeading,
    glossary: RulesTerms = RulesTerms(),
): List<String> {
    val verdict = verdicts.getOrNull(at) ?: return emptyList()
    val above = mutableListOf<Verdict>()
    var depth = verdict.heading.level
    for (item in verdicts.subList(0, at).asReversed()) {
        if (item.heading.level >= depth) continue
        depth = item.heading.level
        above += item
    }
    val top = above.lastOrNull()
    val book = if (top?.heading?.level == 1) bookOf(top.heading.text) else TopHeading.NotABook
    return when (book) {
        is TopHeading.Book -> listOfNotNull(erratum(verdict.heading.text, book, index, glossary)?.id)
        TopHeading.Unheld -> emptyList()
        TopHeading.NotABook -> {
            val section = above.firstNotNullOfOrNull { it as? Verdict.Linked }?.entity?.id
            val owner = section?.let(index.byId::get)?.takeIf { it.kind in SECTIONS }
            (listOfNotNull(owner?.id) + mentions(index, verdict.heading.text, edition, glossary)).distinct()
        }
    }
}

// The entry an erratum's [heading] corrects in [book]. A rules term ("Quiet (p. 9)") names its glossary entity, not a
// spell that shares its name; other lore ("Research") is the entry only where nothing else has its name.
private fun erratum(heading: String, book: TopHeading.Book, index: EntityIndex, glossary: RulesTerms): Entity? {
    // Without its page and a glossary label: "Hide [Action] (p. 9)" is the term Hide.
    val term = singular(slug(LABEL.replace(PAGE.replace(heading, ""), "")))
    fun lore(terms: Boolean): List<String> =
        index.byId.values.filter { if (terms) glossary.isTerm(it) else it.lore }.map { it.kind }.distinct()
    fun match(kinds: List<String>?): Entity? =
        // By its name, not a feature's that ends with it ("Gloom" for "Deep Gloom").
        index.match(heading, EntityIndex.Scope(book.plugin, book.edition, kinds, asked = false, adventure = null))
            ?.takeIf { it.ofBook == book.plugin && it.kind != "ruling" }
    return if (term in glossary.terms || term in glossary.termNames(index, book.edition)) {
        match(lore(true))
    } else {
        match(null) ?: match(lore(false))?.takeIf { singular(slug(it.name)) == term }
    }
}

package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.numberText

// The classes, subclasses and features of the 2014 books, which print them under plain headings. A class title is one
// of the twelve class names, in no particular order.

internal val classTitle = JsRegex("^(Barbarian|Fighter|Paladin|Ranger|Bard|Cleric|Druid|Monk|Rogue|Warlock|Sorcerer|Wizard)s?$")
private val levelInText = JsRegex("""\b(\d+)(?:st|nd|rd|th) level\b""")

// A later book prints a feature's level on its first line instead: "3rd-level Path of the Ember feature".
private val levelLine = JsRegex("""^(\d+)(?:st|nd|rd|th)-level [^\n]* feature(?:\n|$)""")

// An invocation or a spell can sit under the same headings, and a table's title is only its label.
private val notAFeature = JsRegex("""^(?:Prerequisite\b|\w+ cantrip\b|\d(?:st|nd|rd|th)-level (?![^\n]* feature(?:\n|$)))""")
private val mechanicsOnly = JsRegex("^(?:Spellcasting|Pact Magic|Font of Magic)$")

// A later book's section of optional features, and one of new options ("Maneuver Options").
private val optionalSection = JsRegex("^Optional Class Features?$| Options$")
private val backgroundFeature = JsRegex("^Feature: (.+)$")

private fun isTableTitle(item: BookHeading) = "Table-Title" in item.attributes

private fun levelOf(text: String): Double? = levelInText.find(text)?.groups?.get(1)?.toDouble()

private fun firstLineLevelOf(text: String): Double? = (levelLine.find(text) ?: levelInText.find(text))?.groups?.get(1)?.toDouble()

// A level as a slug writes it: "07th" as 7, none as "null", and one too long for a number as "Infinity".
private fun levelText(level: Double?) = when {
    level == null -> "null"
    level.isFinite() -> numberText(level)
    else -> "Infinity"
}

/** Each slug unique among those [used], counting up from 2 after the first. */
private fun uniqueIn(used: MutableSet<String>, base: String): String {
    var slug = base
    var n = 2
    while (slug in used) slug = "$base-${n++}"
    used += slug
    return slug
}

/**
 * The subclasses a 2014 book prints with plain headings, each feature's level in its text. Never on a page with whole
 * classes, whose chapters have other headings that could read so, nor where a whole 2014 class is printed.
 */
internal fun olderSubclasses(html: String, headings: List<BookHeading>): List<BookSubclass> {
    if (classChapters(html).isNotEmpty()) return emptyList()
    fun classOf(heading: BookHeading) = if (heading.tag <= 2) classTitle.find(heading.title)?.groups?.get(1) else null
    var className = ""
    for (heading in headings) {
        if (heading.tag == 1) className = ""
        className = classOf(heading) ?: className
        if (className.isNotEmpty() && heading.title == "Class Features") return emptyList()
    }
    return headings.mapNotNull { heading ->
        if (heading.tag == 1) className = ""
        val named = classOf(heading)
        if (named != null) className = named
        if (named != null || className.isEmpty() || heading.tag > 3) return@mapNotNull null
        val under = headingsUnder(headings, heading)
        // Only its own features, not those of the subclasses under a heading such as "Primal Paths".
        val stop = under.indexOfFirst { it.tag <= 3 }
        val parts = (if (stop < 0) under else under.subList(0, stop))
            .filter { it.tag == 4 && !isTableTitle(it) }
            .map { item ->
                val text = blockText(bodyOf(html, headings, item) { next -> next.tag <= item.tag && !isTableTitle(next) })
                Triple(item, text, firstLineLevelOf(text))
            }
            .filter { (_, text) -> !notAFeature.test(text) }
        val levels = parts.mapNotNull { it.third }
        // A real subclass adds to several levels, where notes on a class's history only mention one or two.
        if (levels.toSet().size < 3) return@mapNotNull null
        val used = mutableSetOf<String>()
        BookSubclass(
            className,
            heading.title,
            parts.map { (item, text, level) ->
                val base = listOf(className, heading.title, item.title).joinToString("-") { slugOf(it) }
                // Only one more of a name is told apart, by its level, which may be none.
                val slug = if (base in used) "$base-${levelText(level)}" else base
                used += slug
                // A feature with no level of its own, such as an expanded spell list, comes with the subclass.
                BookFeature(slug, item.id, item.title, text, level ?: levels.min(), heading.title)
            },
            emptyList(),
            older = true,
        )
    }
}

/** A 2014 Player's Handbook's class features and its subclasses. */
internal class Handbook(val features: List<BookFeature>, val subclasses: List<BookSubclass>)

/**
 * The 2014 Player's Handbook prints a class as a heading with its own "Class Features" heading after it, a feature to
 * each heading below that, then its subclasses' heading ("Primal Paths") with a feature to each heading under each
 * subclass. A later heading of the class, as "Eldritch Invocations", lists options, each a feature of its own.
 */
internal fun handbook2014(html: String, headings: List<BookHeading>): Handbook {
    val features = mutableListOf<BookFeature>()
    val subclasses = mutableListOf<BookSubclass>()
    if (classChapters(html).isNotEmpty()) return Handbook(features, subclasses)
    fun bodyBelow(item: BookHeading) = bodyOf(html, headings, item) { next -> next.tag <= item.tag && !isTableTitle(next) }

    // A page made again from the library marks any heading right above a table as its title, though a feature can start so.
    fun tableOnly(item: BookHeading) = isTableTitle(item) && !paragraph.test(bodyBelow(item))
    val used = mutableSetOf<String>()
    var className = ""
    var part: HandbookPart? = null
    for (heading in headings) {
        if (heading.tag == 1) className = ""
        if (heading.tag <= 2) {
            val named = classTitle.find(heading.title)?.groups?.get(1)
            if (named != null) className = named
            part = when {
                named != null || className.isEmpty() -> null
                heading.title == "Class Features" -> HandbookPart.FEATURES
                part == HandbookPart.FEATURES -> HandbookPart.SUBCLASSES
                part == null -> null
                else -> HandbookPart.OPTIONS
            }
            continue
        }
        if (part == null || heading.tag != 3) continue
        if (part != HandbookPart.SUBCLASSES) {
            // The options of a feature, as each Fighting Style, are features too, unlike the rules of casting spells.
            val options = if (mechanicsOnly.test(heading.title)) emptyList() else headingsUnder(headings, heading).filter { it.tag == 4 && !tableOnly(it) }
            for (item in listOf(heading) + options) {
                val text = blockText(bodyOf(html, headings, item))
                features += BookFeature(uniqueIn(used, listOf(className, item.title).joinToString("-") { slugOf(it) }), item.id, item.title, text, levelOf(text), "")
            }
            continue
        }
        val parts = headingsUnder(headings, heading).filter { it.tag == 4 && !tableOnly(it) }.map { item ->
            val text = blockText(bodyBelow(item))
            Triple(item, text, levelOf(text))
        }
        val levels = parts.mapNotNull { it.third }
        if (levels.isEmpty()) continue
        subclasses += BookSubclass(
            className,
            heading.title,
            parts.map { (item, text, level) ->
                BookFeature(
                    uniqueIn(used, listOf(className, heading.title, item.title).joinToString("-") { slugOf(it) }),
                    item.id,
                    item.title,
                    text,
                    // A feature with no level of its own, such as a domain's spell list, comes with the subclass.
                    level ?: levels.min(),
                    heading.title,
                )
            },
            emptyList(),
            older = true,
        )
    }
    return Handbook(features, subclasses)
}

/** Where a 2014 class's headings are: its features, its subclasses, or a later heading's options. */
private enum class HandbookPart { FEATURES, SUBCLASSES, OPTIONS }

private val paragraph = JsRegex("""<p\b""")

/**
 * A later book's optional features for each 2014 class, and its new options ("Maneuver Options"): each heading there a
 * feature, and the options under one (each Fighting Style) features too.
 */
internal fun optionalFeatures(html: String, headings: List<BookHeading>): List<BookFeature> {
    if (classChapters(html).isNotEmpty()) return emptyList()
    val used = mutableSetOf<String>()
    var className = ""
    return headings.flatMap { heading ->
        if (heading.tag == 1) className = ""
        className = (if (heading.tag <= 2) classTitle.find(heading.title)?.groups?.get(1) else null) ?: className
        if (className.isEmpty() || heading.tag != 2 || !optionalSection.test(heading.title)) return@flatMap emptyList()
        fun feature(item: BookHeading, optionOf: String?): BookFeature {
            val text = blockText(bodyOf(html, headings, item))
            val slug = uniqueIn(used, listOf(className, item.title).joinToString("-") { slugOf(it) })
            return BookFeature(slug, item.id, item.title, text, firstLineLevelOf(text), "", optionOf)
        }
        val section = heading.title.takeIf { it.endsWith(" Options") }
        headingsUnder(headings, heading).filter { it.tag == 3 }.flatMap { item ->
            listOf(feature(item, section)) + headingsUnder(headings, item).filter { it.tag == 4 }.map { feature(it, item.title) }
        }
    }
}

/** Each Eldritch Invocation, which 2014 books print under a heading of their own rather than with the class. */
internal fun invocationFeatures(html: String, headings: List<BookHeading>): List<BookFeature> =
    headings.filter { it.title == "Eldritch Invocations" }.flatMap { heading ->
        headingsUnder(headings, heading).filter { it.tag == heading.tag + 2 }.map { item ->
            BookFeature(
                listOf("Warlock", item.title).joinToString("-") { slugOf(it) },
                item.id,
                item.title,
                blockText(bodyOf(html, headings, item)),
                null,
                "",
                heading.title,
            )
        }
    }

/** A 2014 background's feature, which it prints under a heading of its own: "Feature: Moss Haven". */
internal fun backgroundFeatures(html: String, headings: List<BookHeading>): List<BookFeature> =
    headings.mapIndexedNotNull { index, heading ->
        val name = backgroundFeature.find(heading.title)?.groups?.get(1)
        val parent = headings.subList(0, index).lastOrNull { it.tag < heading.tag }
        if (name.isNullOrEmpty() || parent == null) return@mapIndexedNotNull null
        BookFeature(listOf(parent.title, name).joinToString("-") { slugOf(it) }, heading.id, name, blockText(bodyOf(html, headings, heading)), null, "")
    }

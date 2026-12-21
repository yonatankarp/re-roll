package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex

// A book's classes as chapters: a class with its core traits and level tables, its features and its subclasses'.

/** A feature a book prints under a heading of its own: its level where the heading or text gives it, its subclass, and the options list it is in. */
internal class BookFeature(
    val slug: String,
    val headingId: String,
    val name: String,
    val text: String,
    val level: Double?,
    val subclass: String,
    val optionOf: String? = null,
)

/** A class printed as a chapter: its traits, its level table, its spell tables, its features and its subclasses'. */
internal class ClassChapter(
    val name: String,
    val traits: Map<String, String>,
    val levelTable: String,
    val spellTables: List<String>,
    val features: List<BookFeature>,
    val subclassFeatures: List<BookFeature>,
)

internal val levelPrefix = JsRegex("^Level (\\d+): ")
private val classFeaturesHeading = JsRegex("Class Features$|^Eldritch Invocation Options$")

private class ChapterFeatures(val features: List<BookFeature>, val subclassFeatures: List<BookFeature>)

private fun chapterFeatures(html: String, name: String, headings: List<BookHeading>, chapter: List<BookHeading>): ChapterFeatures {
    val features = mutableListOf<BookFeature>()
    val subclassFeatures = mutableListOf<BookFeature>()
    val used = mutableSetOf<String>()
    var section = "other"
    var subclass = ""
    var options = ""
    // Only these headings split the chapter; plain h5s, and h4s among the subclasses, stay in the text around them.
    val isBoundary = { item: BookHeading ->
        item.tag <= 3 || "h3-override" in item.attributes || "h4-override" in item.attributes || (item.tag == 4 && section != "subclass")
    }
    for (heading in chapter) {
        if (heading.tag <= 3) {
            options = if (heading.title.endsWith(" Options")) heading.title else ""
            section = when {
                classFeaturesHeading.test(heading.title) -> "base"
                heading.title.endsWith("Subclasses") -> "subclass"
                else -> "other"
            }
            continue
        }
        if (section == "subclass" && "h3-override" in heading.attributes) {
            subclass = heading.title
            continue
        }
        val isFeature = if (section == "base") heading.tag == 4 else section == "subclass" && "h4-override" in heading.attributes
        if (!isFeature) continue
        val level = levelPrefix.find(heading.title)?.groups?.get(1)
        val featureName = levelPrefix.replace(heading.title, "")
        val base = (listOf(name) + listOfNotNull(subclass.takeIf { section == "subclass" }) + featureName).joinToString("-") { slugOf(it) }
        // A feature can have one heading for each level it improves at.
        val slug = if (base in used && !level.isNullOrEmpty()) "$base-$level" else base
        used += slug
        val feature = BookFeature(
            slug,
            heading.id,
            featureName,
            blockText(bodyOf(html, headings, heading, isBoundary)),
            level?.toDouble(),
            subclass,
            options.takeIf { it.isNotEmpty() && section == "base" },
        )
        if (section == "subclass") subclassFeatures += feature else features += feature
    }
    return ChapterFeatures(features, subclassFeatures)
}

// A class that is a chapter of its own sits one heading level higher, and its subclasses have plain headings, so the
// page is read as if it used the same headings as the Player's Handbook.
private fun asHandbookHeadings(headings: List<BookHeading>, chapter: List<BookHeading>): List<BookHeading> {
    var inSubclasses = false
    val moved = chapter.associate { item ->
        if (item.tag == 2) inSubclasses = item.title.endsWith("Subclasses")
        val override = when {
            !inSubclasses -> ""
            item.tag == 3 -> " h3-override"
            item.tag == 4 && levelPrefix.test(item.title) -> " h4-override"
            else -> ""
        }
        // The spell list ends the features rather than being one of them.
        item.start to item.copy(tag = if (item.title.endsWith("Spell List")) 3 else item.tag + 1, attributes = item.attributes + override)
    }
    return headings.map { moved[it.start] ?: it }
}

private val leadingThe = JsRegex("^The ")
private val spellLevelLabel = JsRegex("""Level \d $""")

// "Level 1 Hexweaver Spells", or "Cantrips (Level 0 Hexweaver Spells)": the class's name read as text, whatever it holds.
private fun isSpellCaption(caption: String, name: String): Boolean {
    val label = caption.removeSuffix(")")
    val spells = "$name Spells"
    return label.endsWith(spells) && spellLevelLabel.test(label.dropLast(spells.length))
}

/** The classes a page prints as chapters, each with its core traits and level table. */
internal fun classChapters(html: String): List<ClassChapter> {
    val headings = headingsIn(html)
    return headings.filter { it.tag <= 2 }.mapNotNull { heading ->
        val name = leadingThe.replace(heading.title, "")
        val tables = tablesIn(bodyOf(html, headings, heading))
        val core = tables.firstOrNull { captionOf(it) == "Core $name Traits" }
        val levelTable = tables.firstOrNull { captionOf(it) == "$name Features" }
        if (core == null || levelTable == null) return@mapNotNull null
        val under = headingsUnder(headings, heading)
        val own = under.any { it.tag == 2 && it.title.endsWith("Class Features") }
        val page = if (own) asHandbookHeadings(headings, under) else headings
        val traits = linkedMapOf<String, String>()
        rowsOf(core).forEach { row -> traits[plainText(row.getOrElse(0) { "" })] = plainText(row.getOrElse(1) { "" }) }
        // Only a class with a chapter of its own lists its spells: an earlier book's spells cannot name it.
        val chapter = chapterFeatures(html, name, page, headingsUnder(page, heading))
        ClassChapter(
            name,
            traits,
            levelTable,
            if (own) tables.filter { isSpellCaption(captionOf(it), name) } else emptyList(),
            chapter.features,
            chapter.subclassFeatures,
        )
    }
}

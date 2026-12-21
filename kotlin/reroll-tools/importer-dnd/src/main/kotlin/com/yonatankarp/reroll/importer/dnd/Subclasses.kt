package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ParsedEntry
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// A book's subclasses read into subclass entries, each level's features granted by their ids.

/** A subclass a book prints apart from its class: its features, and the level table it casts by, if any. */
internal class BookSubclass(
    val className: String,
    val name: String,
    val features: List<BookFeature>,
    val castingTable: List<CastingLevel>,
    val older: Boolean = false,
)

/** A level of a subclass's own table of spell slots: its slots and its other columns, each built once. */
internal class CastingLevel(val level: Double, val slots: Value.Sequence, val scaling: Value.Mapping)

private val levelTitle = JsRegex("Level$")
private val digit = JsRegex("""^\d$""")
private val wholeNumber = JsRegex("""^\d+$""")

// A subclass that casts on its own prints a level table with a column for each spell level.
private fun castingTableIn(html: String): List<CastingLevel> {
    for (table in tablesIn(html)) {
        val rows = rowsOf(table).map { row -> row.map(::plainText) }
        val header = rows.firstOrNull { row -> levelTitle.test(row.getOrElse(0) { "" }) && row.any { digit.test(it) } } ?: continue
        return rows.mapNotNull { row ->
            if (!wholeNumber.test(row.getOrElse(0) { "" })) return@mapNotNull null
            fun at(column: String) = row.getOrNull(header.indexOf(column))?.let(::jsNumber)?.takeIf { it != 0.0 && !it.isNaN() } ?: 0.0
            val scaling = linkedMapOf<String, Value>()
            header.drop(1).filter { !digit.test(it) }.forEach { title -> scaling[camelCase(title)] = at(title).number }
            CastingLevel(
                jsNumber(row[0]),
                Value.Sequence(slotsAt(header.filter { digit.test(it) }.map(::at)).map { it.number }),
                Value.Mapping(scaling.toList()),
            )
        }
    }
    return emptyList()
}

// World of Warcraft prints "Oath of the Ebon Blade (Paladin Subclass)".
private val subclassTitle = JsRegex("""^(.+) \(([A-Z][a-z]+)(?: Subclass)?\)$""")

/** The subclasses a page prints apart from their classes: as "Name (Class)" above "Level N: Feature", or as 2014 books do. */
internal fun bookSubclasses(html: String): List<BookSubclass> {
    // A stat block's title can outrank the features around it, and it belongs to the feature that grants it.
    val headings = headingsIn(html).filter { !isStatBlockTitle(html, it.start) }
    val modern = headings.mapNotNull { heading ->
        val match = subclassTitle.find(heading.title)
        val name = match?.groups?.get(1)
        val className = match?.groups?.get(2)
        // Tag 3 and below, as a chapter heading can read "Classes (Continued)".
        if (name.isNullOrEmpty() || className.isNullOrEmpty() || heading.tag < 3) return@mapNotNull null
        val levelled = headingsUnder(headings, heading).filter { levelPrefix.test(it.title) }
        if (levelled.isEmpty()) return@mapNotNull null
        val starts = levelled.map { it.start }.toSet()
        val used = mutableSetOf<String>()
        val features = levelled.map { item ->
            val level = levelPrefix.find(item.title)?.groups?.get(1)
            val featureName = levelPrefix.replace(item.title, "")
            val base = listOf(className, name, featureName).joinToString("-") { slugOf(it) }
            val slug = if (base in used) "$base-${level.orEmpty()}" else base
            used += slug
            BookFeature(
                slug,
                item.id,
                featureName,
                blockText(bodyOf(html, headings, item) { next -> next.start in starts || next.tag <= heading.tag }),
                level?.toDouble(),
                name,
            )
        }
        BookSubclass(className, name, features, castingTableIn(bodyOf(html, headings, heading)))
    }
    return modern + olderSubclasses(html, headings) + handbook2014(html, headings).subclasses
}

private fun bookSubclassEntries(html: String, pluginId: String, knownIds: List<String>?): List<ParsedEntry> {
    val own = classChapters(html).map { it.name }.toSet()
    return bookSubclasses(html).mapNotNull { subclass ->
        val classSlug = slugOf(subclass.className)
        val classId = if (subclass.className in own || knownIds == null) "$pluginId:class/$classSlug" else knownId(knownIds, "class", classSlug)
        // Its features are still imported, so they are ready if that class ever arrives.
        if (classId == null) return@mapNotNull null
        val slug = "$classSlug-${slugOf(subclass.name)}"
        val byLevel = subclass.features.groupBy { it.level ?: 0.0 }
        val levels = (byLevel.keys + subclass.castingTable.map { it.level }).distinct().sorted()
        ParsedEntry(
            slug,
            mapping(
                "id" to "$pluginId:subclass/$slug".text,
                "name" to subclass.name.text,
                "class" to classId.text,
                ("edition" to "2014".text).takeIf { subclass.older },
                "levels" to Value.Sequence(
                    levels.map { level ->
                        val casting = subclass.castingTable.firstOrNull { it.level == level }
                        mapping(
                            "level" to level.number,
                            "grants" to Value.Sequence(byLevel[level].orEmpty().map { featureId(pluginId, it.slug).text }),
                            casting?.let { "slots" to it.slots },
                            casting?.let { "scaling" to it.scaling },
                        )
                    },
                ),
            ),
            emptyList(),
        )
    }
}

/**
 * The subclasses a page prints, each id under [pluginId]: those of its own classes' chapters, then those printed apart.
 * One printed apart names its class among [knownIds] unless the page holds it, and is left out where they hold none;
 * with no known ids it names the page's own.
 */
fun parseSubclassesFromHtml(html: String, pluginId: String, knownIds: List<String>?): List<ParsedEntry> =
    parseChapterSubclasses(html, pluginId) + bookSubclassEntries(html, pluginId, knownIds)

private fun parseChapterSubclasses(html: String, pluginId: String): List<ParsedEntry> = classChapters(html).flatMap { chapter ->
    chapter.subclassFeatures.groupBy { it.subclass }.map { (name, features) ->
        val slug = "${slugOf(chapter.name)}-${slugOf(name)}"
        val byLevel = features.mapNotNull { feature -> feature.level?.let { it to feature } }.groupBy({ it.first }, { it.second })
        ParsedEntry(
            slug,
            mapping(
                "id" to "$pluginId:subclass/$slug".text,
                "name" to name.text,
                "class" to "$pluginId:class/${slugOf(chapter.name)}".text,
                "levels" to Value.Sequence(
                    byLevel.map { (level, items) ->
                        mapping("level" to level.number, "grants" to Value.Sequence(items.map { featureId(pluginId, it.slug).text }))
                    },
                ),
            ),
            features.filter { it.level == null }.map { "no level in the heading of ${it.name}" },
        )
    }
}

package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.importer.draft.ParsedEntry
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// A book's classes read into class entries, each level's features found through the heading its table links to.

internal fun featureId(pluginId: String, slug: String) = "$pluginId:feature/$slug"

private val dice = JsRegex("""^(\d+)?d(\d+)$""", "i")
private val leadingNumber = JsRegex("""^[+]?(\d+)""")
private val finalDie = JsRegex("Die$")

/** A column of a level table that grows with level: its key and each level's number. */
private class ScalingColumn(val key: String, val values: List<Double?>)

// The content holds only numbers, so a die column keeps whichever part changes with level.
private fun scalingColumn(title: String, cells: List<String>): ScalingColumn {
    val key = camelCase(title)
    val found = cells.mapNotNull { dice.find(it) }
    val first = found.firstOrNull() ?: return ScalingColumn(key, cells.map { cell -> leadingNumber.find(cell)?.groupValues?.get(1)?.toDouble() })
    val sameCount = found.all { it.groups[1] == first.groups[1] }
    return ScalingColumn(
        if (sameCount) "${finalDie.replace(key, "")}Die" else "${key}D${first.groupValues[2]}",
        cells.map { cell ->
            val match = dice.find(cell) ?: return@map null
            jsNumber(if (sameCount) match.groupValues[2] else match.groups[1] ?: "1")
        },
    )
}

/** Each slot count up to the last spell level that has any. */
internal fun slotsAt(values: List<Double>): List<Double> = values.subList(0, values.indexOfLast { it > 0 } + 1)

private val SKILLS = Skill.entries.map { it.name.replaceFirstChar(Char::lowercaseChar) }
private val chooseCount = JsRegex("""Choose (?:any )?(\d+)""", "i")
private val skillBreak = JsRegex(""",|\bor\b""")

// "Choose 2: Athletics, Insight, or Survival" as a choice of skills; one naming none of them chooses from all.
private fun skillChoice(text: String): Value.Mapping? {
    val count = chooseCount.find(text)?.groups?.get(1) ?: return null
    val named = skillBreak.split(text.split(":").getOrElse(1) { "" }).map { camelCase(it.orEmpty()) }.filter { it in SKILLS }
    return mapping(
        "kind" to "skills".text,
        "id" to "skills".text,
        "count" to count.toDouble().number,
        "from" to Value.Sequence(named.ifEmpty { SKILLS }.map { it.text }),
    )
}

private val notScaling = JsRegex("""^(?:Level|Proficiency Bonus|Class Features|\d|Spell Slots|Slot Level)""")
private val wholeNumber = JsRegex("""^\d+$""")
private val oneDigit = JsRegex("""^\d$""")
private val optionsSuffix = JsRegex(" Options$")
private val upperLetter = JsRegex("[A-Z]", "g")
private val featureLink = JsRegex("""<a\b[^>]*href="[^"#]*#([^"]*)"[^>]*>([\s\S]*?)</a>""", "g")
private val masteryKinds = JsRegex("""\b(one|two|three|four|five|six) kinds?\b""", "i")

/** A level of a class's table, its scaling numbers kept open for a count its features' text gives. */
private class ClassLevel(val level: Double, val grants: List<String>, val choices: List<Value>, val slots: List<Double>, val scaling: LinkedHashMap<String, Value>)

private class Levels(val levels: List<ClassLevel>, val notes: List<String>)

private fun parseLevels(chapter: ClassChapter, pluginId: String): Levels {
    val rows = rowsOf(chapter.levelTable)
    val header = rows.firstOrNull { plainText(it.getOrElse(0) { "" }) == "Level" }
    val body = rows.filter { wholeNumber.test(plainText(it.getOrElse(0) { "" })) }
    val titles = header.orEmpty().map(::plainText)
    fun textAt(row: List<String>, index: Int) = plainText(row.getOrElse(index) { "" })
    val columns = titles.mapIndexedNotNull { index, title -> if (notScaling.test(title)) null else scalingColumn(title, body.map { textAt(it, index) }) }
    val slotColumns = titles.indices.filter { oneDigit.test(titles[it]) }
    val featuresAt = titles.indexOf("Class Features")
    val pactSlots = titles.indexOf("Spell Slots")
    val pactLevel = titles.indexOf("Slot Level")
    val known = chapter.features.associate { it.headingId to it.slug }
    val missing = linkedSetOf<String>()
    val noSpellLevel = linkedSetOf<String>()
    val skills = skillChoice(chapter.traits.entries.firstOrNull { it.key.startsWith("Skill") }?.value.orEmpty())
    // An options list is offered as the table's matching column grows: "Eldritch Invocation Options" by "Invocations".
    // One list of options is offered at each level, the same value each time.
    val optionChoices = chapter.features.mapNotNull { it.optionOf }.distinct().mapNotNull { title ->
        val prefix = camelCase(optionsSuffix.replace(title, ""))
        val column = columns.firstOrNull { it.key.startsWith(prefix) } ?: return@mapNotNull null
        column to Value.Sequence(chapter.features.filter { it.optionOf == title }.map { featureId(pluginId, it.slug).text })
    }
    fun optionsAt(rowIndex: Int) = optionChoices.mapNotNull { (column, from) ->
        val count = (column.values.getOrNull(rowIndex) ?: 0.0) - (column.values.getOrNull(rowIndex - 1) ?: 0.0)
        if (count > 0) {
            mapping(
                "kind" to "option".text,
                "id" to upperLetter.replace(column.key) { "-${it.value.lowercase()}" }.text,
                "count" to count.number,
                "from" to from,
            )
        } else {
            null
        }
    }
    val levels = body.mapIndexed { rowIndex, row ->
        val grants = linkedSetOf<String>()
        for (link in featureLink.findAll(row.getOrElse(featuresAt) { "" })) {
            val slug = known[link.groupValues[1]]
            if (!slug.isNullOrEmpty()) grants += featureId(pluginId, slug) else missing += plainText(link.groupValues[2])
        }
        val slots = if (pactSlots >= 0) {
            val printed = textAt(row, pactLevel)
            val pactLevelAt = jsNumber(printed)
            // A slot level that is no spell level (not a number, a fraction, past the ninth) has no empty slots below it.
            val isSpellLevel = pactLevelAt % 1 == 0.0 && pactLevelAt <= 9
            if (!isSpellLevel) noSpellLevel += printed
            List(if (isSpellLevel) maxOf(0.0, pactLevelAt - 1).toInt() else 0) { 0.0 } + jsNumber(textAt(row, pactSlots))
        } else {
            slotColumns.map { index -> jsNumber(textAt(row, index)).takeIf { it != 0.0 && !it.isNaN() } ?: 0.0 }
        }
        val scaling = linkedMapOf<String, Value>()
        columns.forEach { column -> column.values.getOrNull(rowIndex)?.let { scaling[column.key] = it.number } }
        ClassLevel(jsNumber(textAt(row, 0)), grants.toList(), listOfNotNull(skills?.takeIf { rowIndex == 0 }) + optionsAt(rowIndex), slotsAt(slots), scaling)
    }
    // A table with no Weapon Mastery column has the feature's own text give the count, from the level it comes at.
    val mastery = chapter.features.firstOrNull { it.slug.endsWith("-weapon-mastery") }
    val from = levels.indexOfFirst { level -> level.grants.any { it.endsWith("-weapon-mastery") } }
    if (mastery != null && from >= 0 && columns.none { it.key == "weaponMastery" }) {
        val word = masteryKinds.find(mastery.text)?.groups?.get(1)
        val count = if (word != null) NUMBER_WORDS.indexOf(word.lowercase()) + 1.0 else 2.0
        levels.drop(from).forEach { it.scaling["weaponMastery"] = count.number }
    }
    val notes = listOfNotNull(
        missing.takeIf { it.isNotEmpty() }?.let { "table links with no feature: ${it.joinToString(", ")}" },
        "pact slots are stored as ordinary slots, and only a granted Pact Magic feature brings them back on a short rest".takeIf { pactSlots >= 0 },
        noSpellLevel.takeIf { it.isNotEmpty() }?.let { "pact slot levels that are no spell level, stored with no empty slots below: ${it.joinToString(", ")}" },
    )
    return Levels(levels, notes)
}

private fun ClassLevel.value() = mapping(
    "level" to level.number,
    "grants" to Value.Sequence(grants.map { it.text }),
    ("choices" to Value.Sequence(choices)).takeIf { choices.isNotEmpty() },
    "slots" to Value.Sequence(slots.map { it.number }),
    "scaling" to Value.Mapping(scaling.toList()),
)

private val spellHeader = JsRegex("""^(?:Level ([1-9]) ([A-Z][a-z]+)|([A-Z][a-z]+) Cantrip) \((.*)$""")
private val spellFooter = JsRegex("""^(?:\d+|System Reference Document 5\.2)$""")
private val lineBreak = JsRegex("""\r?\n""")

// The slugs of the spells a page's spell text holds, each named by the line before its level and school.
// shortcut: repeats the spell split's header, footer and name-line rules; call the split here once slice 22 ports it.
private fun ownSpellSlugs(html: String): Set<String> {
    val lines = lineBreak.split(spellTextFromHtml(html)).map { it.orEmpty().trimmed() }.filter { it.isNotEmpty() && !spellFooter.test(it) }
    return lines.indices.filter { it > 0 && spellHeader.test(lines[it]) }.map { slugOf(lines[it - 1]) }.toSet()
}

private class SpellList(val ids: List<String>, val unknown: List<String>)

// A class a later book adds cannot be named by the spells of earlier ones, so it lists them itself.
private fun spellListOf(chapter: ClassChapter, html: String, pluginId: String, knownIds: List<String>): SpellList {
    val own = ownSpellSlugs(html)
    val ids = mutableListOf<String>()
    val unknown = mutableListOf<String>()
    for (table in chapter.spellTables) {
        // A row with a single cell is a footnote.
        for (row in rowsOf(table).drop(1).filter { it.size > 1 }) {
            val name = plainText(row.getOrElse(0) { "" })
            val slug = slugOf(name)
            val id = if (slug in own) "$pluginId:spell/$slug" else knownId(knownIds, "spell", slug)
            if (id == null) unknown += name else ids += id
        }
    }
    return SpellList(ids, unknown)
}

private val spellcastingAbility = JsRegex("""\b(Strength|Dexterity|Constitution|Intelligence|Wisdom|Charisma) is (?:your|the) spellcasting ability""")
private val martialProperties = JsRegex("""Martial weapons that have the (.+?) propert""", "i")
private val hitDie = JsRegex("""D(\d+)""", "i")
private val simpleWord = JsRegex("simple", "i")
private val martialWord = JsRegex("martial", "i")
private val propertyBreak = JsRegex(""",|\bor\b|\band\b""")

/**
 * The classes a page prints as chapters, each id under [pluginId]: a class's own spells, where it lists them, named by
 * the page's own spells or else among [knownIds], and left out where there are no known ids.
 */
fun parseClassesFromHtml(html: String, pluginId: String, knownIds: List<String>?): List<ParsedEntry> = classChapters(html).map { chapter ->
    fun trait(label: JsRegex) = chapter.traits.entries.firstOrNull { label.test(it.key) }?.value.orEmpty()
    val weapons = trait(JsRegex("^Weapon"))
    val armor = trait(JsRegex("^Armor"))
    val ability = chapter.features.firstNotNullOfOrNull { spellcastingAbility.find(it.text)?.groups?.get(1)?.takeIf { group -> group.isNotEmpty() } }
    val spellcasting = abilitiesIn(ability.orEmpty()).firstOrNull()
    val levels = parseLevels(chapter, pluginId)
    val slug = slugOf(chapter.name)
    val spellList = if (knownIds != null && chapter.spellTables.isNotEmpty()) spellListOf(chapter, html, pluginId, knownIds) else SpellList(emptyList(), emptyList())
    val limited = martialProperties.find(weapons)
    ParsedEntry(
        slug,
        mapping(
            "id" to "$pluginId:class/$slug".text,
            "name" to chapter.name.text,
            "hitDie" to "d${hitDie.find(trait(JsRegex("^Hit Point")))?.groups?.get(1).orEmpty()}".text,
            "primaryAbilities" to Value.Sequence(abilitiesIn(trait(JsRegex("^Primary"))).map { it.text }),
            "savingThrows" to Value.Sequence(abilitiesIn(trait(JsRegex("^Saving"))).map { it.text }),
            "weapons" to Value.Sequence(listOfNotNull("simple".takeIf { simpleWord.test(weapons) }, "martial".takeIf { martialWord.test(weapons) }).map { it.text }),
            limited?.let { found ->
                "martialWeaponProperties" to Value.Sequence(
                    propertyBreak.split(found.groupValues[1]).map { camelCase(it.orEmpty()) }.filter { it.isNotEmpty() }.map { it.text },
                )
            },
            "armor" to Value.Sequence(listOf("light", "medium", "heavy", "shield").filter { it in armor.lowercase() }.map { it.text }),
            spellcasting?.let { "spellcasting" to mapping("ability" to it.text) },
            ("spellList" to Value.Sequence(spellList.ids.map { it.text })).takeIf { spellList.ids.isNotEmpty() },
            "levels" to Value.Sequence(levels.levels.map { it.value() }),
        ),
        levels.notes + listOfNotNull(spellList.unknown.takeIf { it.isNotEmpty() }?.let { "spell list names not found: ${it.joinToString(", ")}" }),
    )
}

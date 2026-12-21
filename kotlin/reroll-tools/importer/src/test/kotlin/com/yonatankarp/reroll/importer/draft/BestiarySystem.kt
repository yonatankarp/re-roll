package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.value.Value

/**
 * A rule system made up for the tests: one parser, for monsters, reading the same invented creatures from any page,
 * and a check that takes an entry with a text id.
 */
class BestiarySystem : ImportSystem {
    override val id = "fixture"

    override val parsers: Map<String, HtmlParser> = mapOf("monsters" to HtmlParser { _, plugin -> creatures(plugin) })

    override val importKinds: Map<String, ImportKind<*>> = emptyMap()

    override fun refusals(folder: String, entry: Value): List<String> =
        if ((entry as? Value.Mapping)?.entries?.any { (name, value) -> name == "id" && value is Value.Text } == true) emptyList() else listOf("no id")
}

private fun text(text: String) = Value.Text(text)

private fun mapping(vararg entries: Pair<String, Value>) = Value.Mapping(entries.toList())

// The same reach placed twice, a text-only creature with notes, a slug met again with no id, one with no id, a slug not safe as a
// file name, and one partly played.
private fun creatures(plugin: String): List<ParsedEntry> {
    val reach = mapping("normal" to Value.Number(5.0), "unit" to text("feet"))
    return listOf(
        ParsedEntry(
            "cinder-hound",
            mapping(
                "id" to text("$plugin:monster/cinder-hound"),
                "name" to text("Cinder Hound"),
                "cr" to Value.Number(0.5),
                "attacks" to Value.Sequence(
                    listOf(mapping("name" to text("Bite"), "reach" to reach), mapping("name" to text("Claw"), "reach" to reach)),
                ),
            ),
            emptyList(),
        ),
        ParsedEntry(
            "soot-wraith",
            mapping(
                "id" to text("$plugin:monster/soot-wraith"),
                "name" to text("Soot Wraith"),
                "automation" to text("text"),
                "text" to text("It drifts.\nIt whispers."),
            ),
            listOf("Its Life Drain is told, not played.", "Its Incorporeal Movement is told."),
        ),
        ParsedEntry("cinder-hound", mapping("name" to text("Cinder Hound")), emptyList()),
        ParsedEntry("ash-crawler", mapping("name" to text("Ash Crawler")), emptyList()),
        ParsedEntry("Bad Slug", mapping("id" to text("x"), "name" to text("Bad")), emptyList()),
        ParsedEntry(
            "ember-imp",
            mapping("id" to text("$plugin:monster/ember-imp"), "name" to text("Ember Imp"), "automation" to text("partial")),
            listOf("Its Sting's poison is told.", "Its Invisibility is told."),
        ),
    )
}

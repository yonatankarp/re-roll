package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ParsedEntry
import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.importer.yaml.yamlText
import java.io.File

// The invented equipment and magic items of `testing/importer/pages/ember-armoury.html`, `ember-workshop.html` and
// `ember-hoard.html`, beside what reading them gives.
object EquipmentPage {
    private val folder = File(System.getProperty("reroll.repository"), "kotlin/testing/importer")

    /** Each page with the parser it is read with, a recorded file for each. */
    val READS = listOf("ember-armoury" to "equipment", "ember-workshop" to "equipment", "ember-hoard" to "magic-items")

    private val parsers: Map<String, (String, String) -> List<ParsedEntry>> = mapOf(
        "equipment" to ::parseEquipmentFromHtml,
        "magic-items" to ::parseMagicItemsFromHtml,
    )

    private fun reads(page: String, parser: String) =
        (readYamlValue(File(folder, "equipment/$page.$parser.json").readText()) as Value.Sequence).items.filterIsInstance<Value.Mapping>()

    private fun slugOfRead(read: Value.Mapping) = (read["slug"] as Value.Text).text

    /** The page's text, for a test that changes one thing in it. */
    fun html(page: String): String = File(folder, "pages/$page.html").readText()

    private fun read(page: String, parser: String): List<ParsedEntry> = parsers.getValue(parser)(html(page), page)

    /** The slugs recorded as read from [page] with [parser], in order. */
    fun expectedSlugs(page: String, parser: String): List<String> = reads(page, parser).map(::slugOfRead)

    /** The slugs [parser] reads from [page], in order. */
    fun slugs(page: String, parser: String): List<String> = read(page, parser).map { it.slug }

    /** What is recorded as read from [page] with [parser] for every entry [slugs] names, in order, written as JSON. */
    fun expected(page: String, parser: String, slugs: List<String>): String = jsonText(Value.Sequence(reads(page, parser).filter { slugOfRead(it) in slugs }))

    /** What [parser] reads from [page] for every entry [slugs] names, in order, written as JSON. */
    fun actual(page: String, parser: String, slugs: List<String>): String = jsonText(
        Value.Sequence(
            read(page, parser).filter { it.slug in slugs }.map { entry ->
                Value.Mapping(listOf("slug" to Value.Text(entry.slug), "notes" to Value.Sequence(entry.notes.map(Value::Text)), "entry" to entry.entry))
            },
        ),
    )

    /** Each entry recorded as read from [page] with [parser], as its draft prints it. */
    fun expectedYaml(page: String, parser: String): List<String> =
        File(folder, "equipment/$page.$parser.yaml").readText().split("---\n").filter { it.isNotEmpty() }

    /** Each entry [parser] reads from [page], as a draft prints it. */
    fun yaml(page: String, parser: String): List<String> = read(page, parser).map { yamlText(it.entry) }
}

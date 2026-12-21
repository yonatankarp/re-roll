package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ParsedEntry
import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.importer.yaml.yamlText
import java.io.File

// The invented classes, subclasses and features of `testing/importer/pages/ember-*.html`, read with the invented ids
// of `testing/importer/classes/known-ids.json` and with none, beside what reading them gives.
object ClassesPage {
    private val folder = File(System.getProperty("reroll.repository"), "kotlin/testing/importer")
    private val knownIds = (readYamlValue(File(folder, "classes/known-ids.json").readText()) as Value.Sequence).items.map { (it as Value.Text).text }

    /** The pages the class parsers are tested on. */
    val PAGES = listOf("ember-classes", "ember-handbook", "ember-options", "ember-guards")

    /** The reads of each page, the oracle's file for each. */
    val PARSERS = listOf("classes", "classes-no-ids", "subclasses", "subclasses-no-ids", "features")

    private val parsers: Map<String, (String, String) -> List<ParsedEntry>> = mapOf(
        "classes" to { html, plugin -> parseClassesFromHtml(html, plugin, knownIds) },
        "classes-no-ids" to { html, plugin -> parseClassesFromHtml(html, plugin, null) },
        "subclasses" to { html, plugin -> parseSubclassesFromHtml(html, plugin, knownIds) },
        "subclasses-no-ids" to { html, plugin -> parseSubclassesFromHtml(html, plugin, null) },
        "features" to ::parseFeaturesFromHtml,
    )

    private fun reads(page: String, parser: String) =
        (readYamlValue(File(folder, "classes/$page.$parser.json").readText()) as Value.Sequence).items.filterIsInstance<Value.Mapping>()

    private fun slugOfRead(read: Value.Mapping) = (read["slug"] as Value.Text).text

    private fun read(page: String, parser: String): List<ParsedEntry> = parsers.getValue(parser)(File(folder, "pages/$page.html").readText(), page)

    /** The slugs the oracle reads from [page] with [parser], in order. */
    fun expectedSlugs(page: String, parser: String): List<String> = reads(page, parser).map(::slugOfRead)

    /** The slugs [parser] reads from [page], in order. */
    fun slugs(page: String, parser: String): List<String> = read(page, parser).map { it.slug }

    /** What the oracle reads from [page] with [parser] for every entry [slugs] names, in order, written as JSON. */
    fun expected(page: String, parser: String, slugs: List<String>): String = jsonText(Value.Sequence(reads(page, parser).filter { slugOfRead(it) in slugs }))

    /** What [parser] reads from [page] for every entry [slugs] names, in order, written as JSON. */
    fun actual(page: String, parser: String, slugs: List<String>): String = jsonText(
        Value.Sequence(
            read(page, parser).filter { it.slug in slugs }.map { entry ->
                Value.Mapping(listOf("slug" to Value.Text(entry.slug), "notes" to Value.Sequence(entry.notes.map(Value::Text)), "entry" to entry.entry))
            },
        ),
    )

    /** Each entry the oracle reads from [page] with [parser], as it prints it into its draft. */
    fun expectedYaml(page: String, parser: String): List<String> = File(folder, "classes/$page.$parser.yaml").readText().split("---\n").filter { it.isNotEmpty() }

    /** Each entry [parser] reads from [page], as a draft prints it. */
    fun yaml(page: String, parser: String): List<String> = read(page, parser).map { yamlText(it.entry) }
}

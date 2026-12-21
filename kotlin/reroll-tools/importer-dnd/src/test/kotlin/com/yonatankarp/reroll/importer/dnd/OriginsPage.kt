package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ParsedEntry
import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.importer.yaml.yamlText
import java.io.File

// The invented species, backgrounds and feats of `testing/importer/pages/ember-origins.html`, read with the invented
// ids of `testing/importer/origins/known-ids.json`, beside what reading them gives.
object OriginsPage {
    private val folder = File(System.getProperty("reroll.repository"), "kotlin/testing/importer")
    private val page = File(folder, "pages/ember-origins.html").readText()
    private val knownIds = (readYamlValue(File(folder, "origins/known-ids.json").readText()) as Value.Sequence).items.map { (it as Value.Text).text }

    private val parsers: Map<String, (String, String) -> List<ParsedEntry>> = mapOf(
        "species" to ::parseSpeciesFromHtml,
        "species-traits" to ::parseSpeciesTraits,
        "backgrounds" to { html, plugin -> parseBackgroundsFromHtml(html, plugin, knownIds) },
        "feats" to ::parseFeatsFromHtml,
        "feat-features" to ::parseFeatFeatures,
    )

    private fun reads(parser: String) = (readYamlValue(File(folder, "origins/$parser.json").readText()) as Value.Sequence).items.filterIsInstance<Value.Mapping>()

    private fun slugOfRead(read: Value.Mapping) = (read["slug"] as Value.Text).text

    private fun read(parser: String): List<ParsedEntry> = parsers.getValue(parser)(page, "ember-origins")

    /** The slugs recorded as read with [parser], in order. */
    fun expectedSlugs(parser: String): List<String> = reads(parser).map(::slugOfRead)

    /** The slugs [parser] reads from the page, in order. */
    fun slugs(parser: String): List<String> = read(parser).map { it.slug }

    /** What is recorded as read with [parser] for the entries [slugs] names, written as JSON. */
    fun expected(parser: String, slugs: List<String>): String = jsonText(Value.Sequence(slugs.map { slug -> reads(parser).first { slugOfRead(it) == slug } }))

    /** What [parser] reads from the page for the entries [slugs] names, written as JSON. */
    fun actual(parser: String, slugs: List<String>): String = jsonText(
        Value.Sequence(
            slugs.map { slug ->
                val entry = read(parser).first { it.slug == slug }
                Value.Mapping(listOf("slug" to Value.Text(entry.slug), "notes" to Value.Sequence(entry.notes.map(Value::Text)), "entry" to entry.entry))
            },
        ),
    )

    /** Each entry recorded as read with [parser], as its draft prints it. */
    fun expectedYaml(parser: String): List<String> = File(folder, "origins/$parser.yaml").readText().split("---\n").filter { it.isNotEmpty() }

    /** Each entry [parser] reads from the page, as a draft prints it. */
    fun yaml(parser: String): List<String> = read(parser).map { yamlText(it.entry) }
}

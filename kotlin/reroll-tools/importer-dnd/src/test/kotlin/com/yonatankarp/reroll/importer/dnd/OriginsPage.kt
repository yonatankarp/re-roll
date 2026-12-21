package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.io.File

private const val ORIGINS_PAGE = "ember-origins"

private val knownOriginIds = (readYamlValue(File(System.getProperty("reroll.repository"), "kotlin/testing/importer/origins/known-ids.json").readText()) as Value.Sequence)
    .items.map { (it as Value.Text).text }

// The invented species, backgrounds and feats of `testing/importer/pages/ember-origins.html`, read with the invented
// ids of `testing/importer/origins/known-ids.json`, beside what reading them gives, recorded by parser alone.
object OriginsPage {
    private val page = RecordedPages(
        "origins",
        mapOf(
            "species" to ::parseSpeciesFromHtml,
            "species-traits" to ::parseSpeciesTraits,
            "backgrounds" to { html, plugin -> parseBackgroundsFromHtml(html, plugin, knownOriginIds) },
            "feats" to ::parseFeatsFromHtml,
            "feat-features" to ::parseFeatFeatures,
        ),
    ) { _, parser -> parser }

    /** The slugs recorded as read with [parser], in order. */
    fun expectedSlugs(parser: String): List<String> = page.expectedSlugs(ORIGINS_PAGE, parser)

    /** How many notes each entry recorded as read with [parser] has, in order. */
    fun expectedNotes(parser: String): List<Int> = page.expectedNotes(ORIGINS_PAGE, parser)

    /** The slugs [parser] reads from the page, in order. */
    fun slugs(parser: String): List<String> = page.slugs(ORIGINS_PAGE, parser)

    /** What is recorded as read with [parser] for the entries [slugs] names, in order, written as JSON. */
    fun expected(parser: String, slugs: List<String>): String = page.expected(ORIGINS_PAGE, parser, slugs)

    /** What [parser] reads from the page for the entries [slugs] names, in order, written as JSON. */
    fun actual(parser: String, slugs: List<String>): String = page.actual(ORIGINS_PAGE, parser, slugs)

    /** Each entry recorded as read with [parser], as its draft prints it. */
    fun expectedYaml(parser: String): List<String> = page.expectedYaml(ORIGINS_PAGE, parser)

    /** Each entry [parser] reads from the page, as a draft prints it. */
    fun yaml(parser: String): List<String> = page.yaml(ORIGINS_PAGE, parser)
}

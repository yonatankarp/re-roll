package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.io.File

private val knownClassIds = (readYamlValue(File(System.getProperty("reroll.repository"), "kotlin/testing/importer/classes/known-ids.json").readText()) as Value.Sequence)
    .items.map { (it as Value.Text).text }

// The invented classes, subclasses and features of `testing/importer/pages/ember-*.html`, read with the invented ids
// of `testing/importer/classes/known-ids.json` and with none, beside what reading them gives.
object ClassesPage : RecordedPages(
    "classes",
    mapOf(
        "classes" to { html, plugin -> parseClassesFromHtml(html, plugin, knownClassIds) },
        "classes-no-ids" to { html, plugin -> parseClassesFromHtml(html, plugin, null) },
        "subclasses" to { html, plugin -> parseSubclassesFromHtml(html, plugin, knownClassIds) },
        "subclasses-no-ids" to { html, plugin -> parseSubclassesFromHtml(html, plugin, null) },
        "features" to ::parseFeaturesFromHtml,
    ),
) {
    val knownIds = knownClassIds

    /** The pages the class parsers are tested on. */
    val PAGES = listOf("ember-classes", "ember-handbook", "ember-options", "ember-guards")

    /** The reads of each page, a recorded file for each. */
    val PARSERS = listOf("classes", "classes-no-ids", "subclasses", "subclasses-no-ids", "features")
}

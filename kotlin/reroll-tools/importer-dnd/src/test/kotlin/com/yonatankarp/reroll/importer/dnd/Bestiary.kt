package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.importer.yaml.yamlText
import java.io.File

// The invented stat blocks of `testing/importer/pages/ember-bestiary.html`, read with the spell book of
// `testing/importer/monsters/spells.json`, beside what reading them gives.
object Bestiary {
    private val folder = File(System.getProperty("reroll.repository"), "kotlin/testing/importer")
    private val page = File(folder, "pages/ember-bestiary.html").readText()
    private val spells = readYamlValue(File(folder, "monsters/spells.json").readText()) as Value.Mapping
    private val reads = (readYamlValue(File(folder, "monsters/ember-bestiary.json").readText()) as Value.Sequence).items.filterIsInstance<Value.Mapping>()

    private fun names(field: String) = (spells[field] as Value.Sequence).items.map { (it as Value.Text).text }

    /** The spell book the bestiary's spellcasters cast from. */
    val book = FakeSpellBook(names("known"), names("unplayable"), names("outOfCombat"))

    /** Each monster the page reads as, with its slug, notes and entry, as the oracle gives them. */
    val monsters: List<Value.Mapping> by lazy {
        parseMonstersFromHtml(page, "ember-bestiary", book).map { Value.Mapping(listOf("slug" to Value.Text(it.slug), "notes" to Value.Sequence(it.notes.map(Value::Text)), "entry" to it.entry)) }
    }

    /** The slugs the page reads as, in order. */
    fun slugs(of: List<Value.Mapping>): List<String> = of.map { (it["slug"] as Value.Text).text }

    /** What reading the monster [slug] gives, written as JSON. */
    fun expected(slug: String): String = jsonText(reads.first { (it["slug"] as Value.Text).text == slug })

    /** The monster [slug] read from the page, written as JSON. */
    fun read(slug: String): String = jsonText(monsters.first { (it["slug"] as Value.Text).text == slug })

    private fun partOf(monster: Value.Mapping, fields: List<String>): String {
        val entry = monster["entry"] as Value.Mapping
        return jsonText(Value.Mapping(fields.map { field -> field to ((if (field == "notes") monster["notes"] else entry[field]) ?: Value.Null) }))
    }

    /** What reading the monster [slug] gives for the [fields] of its entry (its notes as "notes"), written as JSON. */
    fun expectedPart(slug: String, fields: List<String>): String = partOf(reads.first { (it["slug"] as Value.Text).text == slug }, fields)

    /** The [fields] of the monster [slug] read from the page (its notes as "notes"), written as JSON. */
    fun readPart(slug: String, fields: List<String>): String = partOf(monsters.first { (it["slug"] as Value.Text).text == slug }, fields)

    /** The oracle's slugs, in order. */
    val expectedSlugs: List<String> get() = slugs(reads)

    /** Each monster's entry as the oracle prints it into its draft. */
    val expectedYaml: List<String> = File(folder, "monsters/ember-bestiary.yaml").readText().split("---\n")

    /** Each monster's entry read from the page, as a draft prints it. */
    fun yaml(): List<String> = monsters.map { yamlText(it["entry"] ?: Value.Null) }
}

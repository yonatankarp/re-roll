package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.importer.yaml.yamlText
import java.io.File

// The invented stat blocks of `testing/importer/pages/ember-bestiary.html`, read with the invented spells of
// `testing/importer/monsters/spell-content.json` and the rules' answers of `ember-bestiary.rules.json`, beside what
// reading them gives.
object Bestiary {
    private val folder = File(System.getProperty("reroll.repository"), "kotlin/testing/importer")
    private val page = File(folder, "pages/ember-bestiary.html").readText()
    private val rules = (readYamlValue(File(folder, "monsters/ember-bestiary.rules.json").readText()) as Value.Sequence).items.filterIsInstance<Value.Mapping>()

    // A deliberate difference: a listed spell the rules hold and left out, where the list casts others, is told among
    // the monster's notes.
    private val toldSpells = mapOf("ember-adept" to listOf("not automated: Create or Destroy Water"))

    private val reads = (readYamlValue(File(folder, "monsters/ember-bestiary.json").readText()) as Value.Sequence).items.filterIsInstance<Value.Mapping>()
        .map(::withToldSpells)
        .map { if (it["slug"] == Value.Text("ember-knight")) markedForScene(it, "Light") else it }

    private fun withToldSpells(read: Value.Mapping): Value.Mapping {
        val told = toldSpells[(read["slug"] as Value.Text).text] ?: return read
        val notes = (read["notes"] as Value.Sequence).items + told.map(Value::Text)
        return Value.Mapping(read.entries.map { (key, value) -> key to if (key == "notes") Value.Sequence(notes) else value })
    }

    /** The spell book the bestiary's spellcasters cast from. */
    val book = SpellBook(FakeSpellRules(rules))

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

    /** How many notes the oracle gives each monster, in order. */
    val expectedNotes: List<Int> get() = reads.map { ((it["notes"] as? Value.Sequence)?.items.orEmpty()).size }

    /**
     * The invented spells the bestiary's spellcasters cast, as a rules plugin's spells file writes them: all but the
     * one whose activation has nothing to resolve, which D&D's reader refuses and no monster casts.
     */
    val spellsFile: String = (readYamlValue(File(folder, "monsters/spell-content.json").readText()) as Value.Sequence).items
        .filter { (it as Value.Mapping)["id"] != Value.Text("fixture:spell/no-play") }
        .joinToString("") { "- ${jsonText(it)}\n" }

    /** The oracle's slugs, in order. */
    val expectedSlugs: List<String> get() = slugs(reads)

    /** Each monster's entry as the oracle prints it into its draft. */
    val expectedYaml: List<String> = File(folder, "monsters/ember-bestiary.yaml").readText().split("---\n").map { printed ->
        // The ember knight's Light is marked for a scene (markedForScene), after its cost.
        if (printed.startsWith("id: ember-bestiary:monster/ember-knight\n")) printed.replace(knightLightCost, "$1      outOfCombat: scene\n") else printed
    }

    /** Each monster's entry read from the page, as a draft prints it. */
    fun yaml(): List<String> = monsters.map { yamlText(it["entry"] ?: Value.Null) }
}

private val knightLightCost = Regex("""^(  - name: Light\n(?: {4}\S.*\n)*? {4}activation:\n {6}cost:\n(?: {8}.*\n)+)""", RegexOption.MULTILINE)

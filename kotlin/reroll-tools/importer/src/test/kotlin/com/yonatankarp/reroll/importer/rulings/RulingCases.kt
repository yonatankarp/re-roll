package com.yonatankarp.reroll.importer.rulings

import com.yonatankarp.reroll.application.port.input.library.RulingRef
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readJsonValue
import com.yonatankarp.reroll.yaml.library.Entity
import com.yonatankarp.reroll.yaml.library.EntityIndex
import com.yonatankarp.reroll.yaml.library.Heading
import com.yonatankarp.reroll.yaml.library.Verdict
import java.io.File

/**
 * The invented entities, questions, headings and rulings of `testing/importer/rulings/cases.json`, and what the old
 * importer made of each case (`recorded.json`): every name in them is made up.
 */
object RulingCases {
    private val folder = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/rulings")
    private val cases = readJsonValue(folder.resolve("cases.json").readText()) as Value.Mapping
    private val recorded = readJsonValue(folder.resolve("recorded.json").readText()) as Value.Mapping

    private fun text(value: Value?): String = (value as Value.Text).text

    private fun texts(value: Value?): List<String> = (value as Value.Sequence).items.map(::text)

    private fun named(list: Value?, name: String): Value.Mapping =
        (list as Value.Sequence).items.map { it as Value.Mapping }.single { text(it["name"]) == name }

    private fun entity(id: String, name: String, edition: String = "new", lore: Boolean = false) = Entity(
        id = id,
        plugin = id.substringBefore(':'),
        kind = id.substringAfter(':').substringBefore('/'),
        name = name,
        edition = edition,
        lore = lore,
    )

    private val entities = (cases["entities"] as Value.Sequence).items.map { item ->
        item as Value.Mapping
        entity(text(item["id"]), text(item["name"]), item["edition"]?.let(::text) ?: "new", item["lore"] == Value.Flag(true))
    }

    /** The cases' entities, indexed. */
    val index = EntityIndex(entities)

    private fun terms(value: Value?): RulesTerms {
        val written = value as? Value.Mapping ?: return RulesTerms()
        fun set(name: String) = written[name]?.let(::texts)?.toSet()
        return RulesTerms(set("terms").orEmpty(), set("kinds"), set("lower"), set("words").orEmpty())
    }

    /** A question to find names in: its [text], the [edition] of its book and the [glossary]. */
    class Question(val text: String, val edition: String, val glossary: RulesTerms)

    /** The mentions case [name]. */
    fun question(name: String): Question = named(cases["mentions"], name).let { Question(text(it["text"]), text(it["edition"]), terms(it["glossary"])) }

    /** What the old importer found the mentions case [name] names. */
    fun mentioned(name: String): List<String> = texts((recorded["mentions"] as Value.Mapping)[name])

    private val subjects = cases["subjects"] as Value.Mapping

    private fun verdict(heading: Heading, status: String, kind: String, id: String?): Verdict = when (status) {
        "linked" -> Verdict.Linked(heading, index.byId[id] ?: entity(checkNotNull(id), heading.text))
        "missing" -> Verdict.Missing(heading, kind)
        else -> Verdict.Structural(heading)
    }

    /** The compendium's headings, in reading order, as coverage classified them. */
    val verdicts: List<Verdict> = (subjects["verdicts"] as Value.Sequence).items.map { row ->
        val cells = (row as Value.Sequence).items
        val text = text(cells[1])
        val heading = Heading("sa/0001-x#$text", "sa", "0001-x.md", (cells[0] as Value.Number).number.toInt(), text, "On $text.")
        verdict(heading, text(cells[2]), text(cells[3]), cells.getOrNull(4)?.let(::text))
    }

    /** What the compendium's top headings name: its `books` by title, any other heading the compendium's own. */
    fun bookOf(title: String): TopHeading = when (val book = (subjects["books"] as Value.Mapping)[title]) {
        null -> TopHeading.NotABook
        Value.Null -> TopHeading.Unheld
        else -> (book as Value.Mapping).let { TopHeading.Book(text(it["plugin"]), text(it["edition"])) }
    }

    /** A ruling to find the subjects of: its place among the [verdicts] and the [glossary]. */
    class Place(val at: Int, val glossary: RulesTerms)

    /** The subjects case [name]. */
    fun place(name: String): Place = named(subjects["cases"], name).let { Place((it["at"] as Value.Number).number.toInt(), terms(it["glossary"])) }

    /** What the old importer found the ruling of the subjects case [name] rules on. */
    fun ruledOn(name: String): List<String> = texts((recorded["subjects"] as Value.Mapping)[name])

    /** An index to build: its [rulings], every book's [verdicts], and the copies each entity has ([same]). */
    class Shelf(val rulings: List<Ruling>, val verdicts: List<Verdict>, val same: (String) -> List<String>)

    /** The index case [name]: the compendium's headings, then the case's own. */
    fun shelf(name: String): Shelf {
        val case = named(cases["index"], name)
        val rulings = (case["rulings"] as Value.Sequence).items.map { item ->
            item as Value.Mapping
            Ruling(text(item["plugin"]), texts(item["library"]), texts(item["about"]))
        }
        val own = (case["verdicts"] as Value.Sequence).items.map { item ->
            item as Value.Mapping
            val heading = Heading(text(item["id"]), text(item["book"]), text(item["file"]), (item["level"] as Value.Number).number.toInt(), text(item["text"]), "")
            val id = item["entity"]?.let(::text)
            verdict(heading, item["status"]?.let(::text) ?: if (id == null) "structural" else "linked", "unclassified", id)
        }
        val same = case["same"] as? Value.Mapping
        return Shelf(rulings, verdicts + own, { id -> same?.get(id)?.let(::texts).orEmpty() })
    }

    /** Each ruling book's `rulings.json` as the old importer wrote it for the index case [name]. */
    fun files(name: String): Map<String, String> = ((recorded["index"] as Value.Mapping)[name] as Value.Mapping).entries.associate { (book, file) -> book to text(file) }

    /** Each ruling book's [index] written as its `rulings.json`. */
    fun written(index: Map<String, Map<String, List<RulingRef>>>): Map<String, String> = index.mapValues { (_, sections) -> rulingsJson(sections) }
}

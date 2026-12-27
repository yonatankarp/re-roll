package com.yonatankarp.reroll.importer.world

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readJsonValue
import com.yonatankarp.reroll.yaml.library.Entity
import com.yonatankarp.reroll.yaml.library.Heading
import com.yonatankarp.reroll.yaml.library.Verdict
import java.io.File

/**
 * The invented books' headings of `testing/importer/world/drafts/cases.json`, each case a book's verdicts in reading
 * order, and what the old importer drafted from each (`recorded.json`): every name in them is made up.
 */
object WorldCases {
    private val folder = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/world/drafts")
    private val cases = (readJsonValue(folder.resolve("cases.json").readText()) as Value.Sequence).items.map { it as Value.Mapping }
    private val recorded = (readJsonValue(folder.resolve("recorded.json").readText()) as Value.Sequence).items

    private fun text(value: Value?): String = (value as Value.Text).text

    /** A case's book drafted, by its name: its book, title, verdicts, files taken, text kinds and world plugin. */
    class Case(
        val book: String,
        val source: Value,
        val verdicts: List<Verdict>,
        val taken: Set<String>,
        val more: Map<String, String>,
        val world: String,
    )

    fun case(name: String): Case {
        val item = cases.single { text(it["name"]) == name }
        val book = text(item["book"])
        val verdicts = (item["verdicts"] as Value.Sequence).items.map { it as Value.Mapping }.map { verdict ->
            val heading = text(verdict["text"])
            val shown = Heading("$book/0001-x#$heading", book, "0001-x.md", (verdict["level"] as Value.Number).number.toInt(), heading, "About $heading.")
            val kind = text(verdict["kind"])
            when (text(verdict["status"])) {
                "linked" -> text(verdict["entity"]).let { id ->
                    Verdict.Linked(shown, Entity(id = id, plugin = id.substringBefore(':'), kind = kind, name = heading, edition = "new"))
                }
                "structural" -> Verdict.Structural(shown)
                else -> Verdict.Missing(shown, kind)
            }
        }
        val more = (item["more"] as Value.Mapping?)?.entries.orEmpty().map { (kind, folder) -> kind to text(folder) }.toMap()
        val taken = (item["taken"] as Value.Sequence).items.map(::text).toSet()
        return Case(book, Value.Text(text(item["source"])), verdicts, taken, more, item["world"]?.let(::text) ?: book)
    }

    /** What the old importer drafted for the case [name], as JSON. */
    fun recorded(name: String): String = jsonText(recorded[cases.indexOfFirst { text(it["name"]) == name }])

    /** [drafts] as the recorded JSON holds them. */
    fun json(drafts: WorldDrafts): String = jsonText(
        Value.Mapping(
            listOf(
                "drafts" to Value.Sequence(drafts.drafts.map { Value.Mapping(listOf("file" to Value.Text(it.file), "entry" to it.entry.value())) }),
                "homeless" to Value.Sequence(drafts.homeless.map(Value::Text)),
            ),
        ),
    )
}

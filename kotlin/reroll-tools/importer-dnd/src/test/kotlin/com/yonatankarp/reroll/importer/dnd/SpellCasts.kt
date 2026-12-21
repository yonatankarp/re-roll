package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.io.File

// The invented spell casts of `testing/importer/monsters/casts.json`, read from the invented spells of
// `spell-content.json` with the rules' answers of `casts.rules.json`, beside what reading each gives.
object SpellCasts {
    private val folder = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/monsters")

    private fun read(name: String): Value = readYamlValue(File(folder, name).readText())

    private val cases = read("casts.json") as Value.Mapping
    private val reads = (read("casts.read.json") as Value.Mapping).let { all ->
        val withLight = "lists with uses per day and slots"
        all.with(withLight to toldNoCombatUse(all[withLight] as Value.Mapping, "Light"))
    }
    private val book = SpellBook(FakeSpellRules((read("casts.rules.json") as Value.Sequence).items.filterIsInstance<Value.Mapping>()))

    /** What reading the casts named gives, each under its name, written as JSON. */
    fun expectedFor(names: List<String>): String = jsonText(Value.Mapping(names.map { it to (reads[it] ?: error("no read for $it")) }))

    private fun numberOrNull(value: Value?): Double? = (value as? Value.Number)?.number

    /** The casts named, each read with the spell book, under its name, written as JSON. */
    fun readAll(names: List<String>): String = jsonText(
        Value.Mapping(
            names.map { name ->
                val case = cases[name] as Value.Mapping
                val text = (case["text"] as Value.Text).text
                val result = if ((case["kind"] as Value.Text).text == "nothing") {
                    Value.Mapping(listOf("nothing" to Value.Flag(book.nothingToCast(spellcastingItems(text)))))
                } else {
                    val use = case["use"] as Value.Mapping
                    val caster = case["caster"] as Value.Mapping
                    val spellUse = SpellUse(
                        (use["cost"] as Value.Sequence).items,
                        numberOrNull(use["perDay"]),
                        (use["resource"] as? Value.Text)?.text,
                        numberOrNull(use["recharge"]),
                    )
                    val casting = Caster(numberOrNull(caster["dc"]), numberOrNull(caster["toHit"]), numberOrNull(caster["mod"]))
                    val notes = mutableListOf<String>()
                    val actions = if ((case["kind"] as Value.Text).text == "cast") {
                        castActions(text, spellUse, casting, book, notes)
                    } else {
                        spellcastingActions(text, spellUse.cost, casting, book, notes)
                    }
                    Value.Mapping(listOf("actions" to Value.Sequence(actions), "notes" to Value.Sequence(notes.map(Value::Text))))
                }
                name to result
            },
        ),
    )
}

package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value

/**
 * The run's spells and the rules as a list of what each was asked and gave: a spell by its name, whether a resolution
 * does anything, and an activation scaled by a step. A question it was never asked fails the test that asks it.
 */
class FakeSpellRules(calls: List<Value.Mapping>) : SpellRules {
    private fun seam(name: String) = { call: Value.Mapping -> (call["seam"] as? Value.Text)?.text == name }

    private val spells = calls.filter(seam("spell")).associate { (it["name"] as? Value.Text)?.text.orEmpty() to it["out"] }
    private val doing = calls.filter(seam("doesSomething")).associate { jsonText(it["resolution"] ?: Value.Null) to it["out"] }
    private val scaled = calls.filter(seam("scaleActivation"))
        .associate { listOf("activation", "step", "times").joinToString("\n") { name -> jsonText(it[name] ?: Value.Null) } to it["out"] }

    override fun spell(name: String): Value.Mapping? {
        check(name in spells) { "No spell was asked for by the name $name" }
        return spells[name] as? Value.Mapping
    }

    override fun doesSomething(resolution: Value.Mapping): Boolean =
        (doing[jsonText(resolution)] as? Value.Flag ?: error("No such resolution was asked about")).flag

    override fun scaleActivation(activation: Value.Mapping, step: Value.Mapping, times: Double): Value.Mapping =
        scaled[listOf(jsonText(activation), jsonText(step), jsonText(Value.Number(times))).joinToString("\n")] as? Value.Mapping
            ?: error("No such activation was asked to scale")
}

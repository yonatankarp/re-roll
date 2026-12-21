package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.doesSomething
import com.yonatankarp.reroll.dnd.yaml.scaleActivation
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * The spells of the rules a book requires and the rules' own answers about them. A spell's name finds every printing
 * among the [ids] whose name is its slug, in their order, each as [written] gives its file's entry and read through
 * the spell schema drafts were first written against, its defaults filled; of those, the first with an activation, or
 * else the first. A printing that schema refuses is kept as its file writes it, since the rules read it.
 */
internal class RulesSpells(ids: List<ContentId>, private val written: (ContentId) -> Yaml.Mapping?) : SpellRules {
    private val printings = ids.filter { it.kind == SPELL }.groupBy { it.name }

    override fun spell(name: String): Value.Mapping? {
        val spells = printings[slugOf(name)].orEmpty().mapNotNull { id ->
            written(id)?.let { file -> OldSpellSchema.read(file) ?: valueOf(file) }
        }
        return spells.firstOrNull { truthy(it["activation"]) } ?: spells.firstOrNull()
    }

    // Whether the oracle's script took [value] as true: anything but nothing, null, false, zero and empty text.
    private fun truthy(value: Value?): Boolean = when (value) {
        null, Value.Null -> false
        is Value.Flag -> value.flag
        is Value.Number -> value.number != 0.0 && !value.number.isNaN()
        is Value.Text -> value.text.isNotEmpty()
        else -> true
    }

    override fun doesSomething(resolution: Value.Mapping): Boolean = doesSomething(yamlOf(resolution))

    override fun scaleActivation(activation: Value.Mapping, step: Value.Mapping, times: Double): Value.Mapping =
        valueOf(scaleActivation(yamlOf(activation), yamlOf(step), times))
}

private const val SPELL = "spell"

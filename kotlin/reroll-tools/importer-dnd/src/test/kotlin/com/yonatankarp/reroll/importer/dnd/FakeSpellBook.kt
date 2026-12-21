package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value

/**
 * A spell book of the spells [known] names: one [unplayable] lists is told as left out and cast as nothing, and an
 * entry is handled with nothing to cast where every spell it lists is [outOfCombat]. A spell cast is an action of its
 * name holding the use and the caster's numbers it was cast with, so what the caller hands it shows.
 */
class FakeSpellBook(private val known: List<String>, private val unplayable: List<String>, private val outOfCombat: List<String>) : SpellBook {
    private fun nameOf(item: String) = item.substringBefore("(").trimEnd()

    private fun numberOrNull(number: Double?): Value = number?.let { Value.Number(it) } ?: Value.Null

    override fun spellAction(item: String, use: SpellUse, caster: Caster, notes: MutableList<String>): Value.Mapping? {
        val name = nameOf(item)
        if (name !in known) return null
        if (name in unplayable) {
            notes += "partial: $name: left out"
            return null
        }
        return Value.Mapping(
            listOf("name" to Value.Text(name)) +
                listOfNotNull(use.recharge?.let { "recharge" to Value.Number(it) }, use.perDay?.let { "perDay" to Value.Number(it) }) +
                listOf(
                    "activation" to Value.Mapping(
                        listOf(
                            "cost" to Value.Sequence(use.cost + listOfNotNull(use.resource?.let { Value.Mapping(listOf("resource" to Value.Text(it))) })),
                            "targeting" to Value.Mapping(listOf("self" to Value.Flag(true))),
                            "resolution" to Value.Mapping(listOf("kind" to Value.Text("automatic"), "damage" to Value.Sequence(emptyList()), "effects" to Value.Sequence(emptyList()))),
                            "caster" to Value.Mapping(listOf("dc" to numberOrNull(caster.dc), "toHit" to numberOrNull(caster.toHit), "mod" to numberOrNull(caster.mod))),
                        ),
                    ),
                ),
        )
    }

    override fun nothingToCast(items: List<String>): Boolean = items.isNotEmpty() && items.all { nameOf(it) in outOfCombat }
}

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
 * else the first. A part of a printing that schema refuses is kept as its file writes it, since the rules read it.
 *
 * An SRD monster the spell names (`monster:`, as a raised corpse) is named as the one monster of its slug the other
 * plugins read hold, the book's own or one it requires, where its name is the SRD's but for case and punctuation and its
 * CR, as its text prints it, is no higher; where either prints no CR (the SRD's never do), where the two have the same
 * AC, HP and six abilities, the same printed creature. Otherwise the SRD's is kept, the weaker, and, where another plugin holds one
 * of that slug, why is told in [kept]. Any other monster id is left as written.
 */
internal class RulesSpells(ids: List<ContentId>, private val written: (ContentId) -> Yaml.Mapping?) : SpellRules {
    private val printings = ids.filter { it.kind == SPELL }.groupBy { it.name }
    private val monsters = ids.filter { it.kind == MONSTER && it.plugin.value != SRD }.groupBy { it.name }
    private val told = linkedSetOf<String>()

    /** Why an SRD monster a spell names was kept where another plugin read holds one of its slug, each told once. */
    val kept: List<String> get() = told.toList()

    override fun spell(name: String): Value.Mapping? {
        val spells = printings[slugOf(name)].orEmpty().mapNotNull { id ->
            written(id)?.let { file -> OldSpellSchema.readPrinting(file) ?: valueOf(file) }
        }
        return (spells.firstOrNull { truthy(it["activation"]) } ?: spells.firstOrNull())?.let(::ranked)
    }

    // [mapping] with each monster it names as the best-ranked monster of that name; one left alone is the same value.
    private fun ranked(mapping: Value.Mapping): Value.Mapping {
        val entries = mapping.entries.map { (key, item) -> key to if (key == MONSTER && item is Value.Text) bestRanked(item) else ranked(item) }
        return if (entries.indices.all { entries[it].second === mapping.entries[it].second }) mapping else Value.Mapping(entries)
    }

    private fun ranked(value: Value): Value = when (value) {
        is Value.Mapping -> ranked(value)
        is Value.Sequence -> value.items.map(::ranked).let { items -> if (items.indices.all { items[it] === value.items[it] }) value else Value.Sequence(items) }
        else -> value
    }

    private fun bestRanked(monster: Value.Text): Value.Text {
        val id = ContentId.parse(monster.text)?.takeIf { it.kind == MONSTER && it.plugin.value == SRD } ?: return monster
        val candidates = monsters[id.name].orEmpty()
        val candidate = candidates.singleOrNull()
        val srd = written(id)?.let(::valueOf)
        val other = candidate?.let(written)?.let(::valueOf)
        val why = when {
            candidates.isEmpty() -> return monster
            candidate == null -> "${candidates.joinToString(", ")} share its name"
            srd == null || other == null || plain(srd["name"]) != plain(other["name"]) -> "$candidate is not named as it is"
            else -> {
                val (srdCr, otherCr) = crOf(srd) to crOf(other)
                when {
                    srdCr == null || otherCr == null ->
                        if (sameCore(srd, other)) return Value.Text("$candidate") else "$candidate or the SRD's prints no CR, and their AC, HP or abilities differ"
                    otherCr > srdCr -> "$candidate has a higher CR"
                    else -> return Value.Text("$candidate")
                }
            }
        }
        told += "$id kept: $why"
        return monster
    }

    override fun doesSomething(resolution: Value.Mapping): Boolean = doesSomething(yamlOf(resolution))

    override fun scaleActivation(activation: Value.Mapping, step: Value.Mapping, times: Double): Value.Mapping =
        valueOf(scaleActivation(yamlOf(activation), yamlOf(step), times))
}

private const val SPELL = "spell"
private const val MONSTER = "monster"

// A name in lower case with only its letters and digits, or null where there is none.
private fun plain(name: Value?): String? = (name as? Value.Text)?.text?.lowercase()?.filter(Char::isLetterOrDigit)

// Whether two monsters have the same AC, HP and six ability scores, each written.
private fun sameCore(a: Value.Mapping, b: Value.Mapping): Boolean {
    val abilities = { monster: Value.Mapping -> monster["abilities"] as? Value.Mapping }
    val core = { monster: Value.Mapping -> listOf(monster["ac"], monster["hp"]) + ABILITIES.map { abilities(monster)?.get(it) } }
    return core(a).none { it == null } && core(a) == core(b)
}

private val ABILITIES = listOf("str", "dex", "con", "int", "wis", "cha")

// The challenge rating a monster's text prints ("CR 1/4"), or null where it prints none.
private fun crOf(monster: Value.Mapping): Double? {
    val match = CR.find((monster["text"] as? Value.Text)?.text.orEmpty()) ?: return null
    val (whole, over) = match.destructured
    return whole.toDouble() / (over.toDoubleOrNull() ?: 1.0)
}

private val CR = Regex("""\bCR (\d+)(?:/(\d+))?""")

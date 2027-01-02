package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.check.SaveEdge
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A save that goes worse for creatures of the types `creatureTypes` names, as the rules play it: made with Disadvantage
 * (`roll: disadvantage`), or failed without a roll (`fail`). One that goes better for them, one of a people or by any
 * other key is told.
 */
internal val SAVE_EDGE: Reads<SaveEdge> = Keys.map {
    val named = optional("creatureTypes", Values.list(Values.words, atLeastOne = true))
    val roll = required("roll", Values.oneOf(ROLLS, setOf("succeed", "advantage", "immune")))
    val other = tells {
        notPlayed("immuneTo", "minSize", "maxScore")
        notPlayedWhenTrue("charmedByCaster")
    }
    val types = named.orEmpty().mapNotNull(Words.creatureTypes::get).toSet()
    // A people, as an elf is, is no type of creature, and an edge naming no one is for creatures told by its other keys.
    val whole = types.isNotEmpty() && types.size == named?.distinct()?.size
    if (roll != null && !whole && !other) tellAt("creatureTypes", "creatureTypes")
    if (whole && roll != null && !other) SaveEdge(types, roll) else null
}

/** Whether an edge as written only names types of creature a save goes worse for. */
internal fun goesWorse(edge: Yaml?): Boolean {
    val written = edge as? Yaml.Mapping ?: return false
    val named = written["creatureTypes"] as? Yaml.Sequence ?: return false
    return written.entries.size == 2 && (written["roll"] as? Yaml.Text)?.text in ROLLS &&
        named.items.all { (it as? Yaml.Text)?.text in Words.creatureTypes }
}

private val ROLLS = mapOf("disadvantage" to SaveEdge.Roll.Disadvantage, "fail" to SaveEdge.Roll.Fails)

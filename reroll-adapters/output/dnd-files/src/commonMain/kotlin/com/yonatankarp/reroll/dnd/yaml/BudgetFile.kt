package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * The XP an encounter may be worth for each character, by character level, which nothing reads yet: its name, its book
 * and its rows, one or more, each a level from 1 to 20 with its low, moderate and high budgets, checked, and kept by its
 * id.
 */
internal fun readBudget(item: Yaml): Decoded<UnplayedEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    val source = required("source", Values.words)
    val rows = required("rows", Values.list(ROW, atLeastOne = true))
    if (id != null && name != null && source != null && rows != null) UnplayedEntry(id, replaces, library) else null
}

// A level's row: the level, and the XP of a low, a moderate and a high encounter for a character of it.
private val ROW: Reads<Unit> = Keys.map {
    val read = listOf(
        required("level", Values.whole(least = 1, most = 20)),
        required("low", Values.whole(least = 0)),
        required("moderate", Values.whole(least = 0)),
        required("high", Values.whole(least = 0)),
    )
    if (read.all { it != null }) Unit else null
}

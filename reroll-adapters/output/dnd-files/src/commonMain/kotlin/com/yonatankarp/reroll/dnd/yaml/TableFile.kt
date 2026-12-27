package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A random table from a book, which the rules do not roll on yet: its name, its die (`d100`, `2d6`), the headings of
 * its columns, one or more, its rows, one or more, and its book, checked, and kept by its id. Each row covers the die's
 * results from its `min` to its `max`, no fewer, with a cell under each column, and may give what an item it is rolled
 * for gains while it works (`passives`, one or more).
 */
internal fun readTable(item: Yaml): Decoded<UnplayedEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    val die = required("die", DIE)
    val columns = required("columns", Values.list(Values.text, atLeastOne = true))
    val rows = required("rows", Values.list(ROW, atLeastOne = true))
    val source = required("source", Values.words)
    val misfit = if (columns == null) -1 else rows.orEmpty().indexOfFirst { (min, max, cells) -> min > max || cells != columns.size }
    if (misfit >= 0) refuse("rows", Problem.RowMisfit(misfit + 1))
    if (id != null && name != null && die != null && columns != null && rows != null && source != null && misfit < 0) {
        UnplayedEntry(id, replaces, library)
    } else {
        null
    }
}

// A table's die, as a d100 or a 2d6.
private val DIE: Reads<String> = { value, at, found ->
    Values.text(value, at, found)?.let { written ->
        written.takeIf { TABLE_DIE.matches(it) } ?: null.also { found.flaws += Flaw(at, Problem.NotADie) }
    }
}

private val TABLE_DIE = Regex("\\d*d\\d+")

// A row: the least and the most result it covers, and how many cells it has.
private val ROW: Reads<Triple<Int, Int, Int>> = Keys.map {
    val min = required("min", Values.whole(least = 1))
    val max = required("max", Values.whole(least = 1))
    val cells = required("cells", Values.list(Values.text))
    optional("passives", Values.checked(Values.list(PASSIVE, atLeastOne = true)))
    if (min != null && max != null && cells != null) Triple(min, max, cells.size) else null
}

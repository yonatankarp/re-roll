package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A class only a sidekick takes, which the rules do not play yet: its name, its text and its levels, one or more, each
 * from 1 to 20 with its Proficiency Bonus, 2 or more, the ids of the features it gains and the level table's other
 * columns (`values`), checked, and kept by its id.
 */
internal fun readSidekickClass(item: Yaml): Decoded<UnplayedEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    val text = required("text", Values.words)
    val levels = required("levels", Values.list(LEVEL, atLeastOne = true))
    if (id != null && name != null && text != null && levels != null) UnplayedEntry(id, replaces, library) else null
}

// A level of the class: its number, its Proficiency Bonus, its features and its other columns.
private val LEVEL: Reads<Unit> = Keys.map {
    val level = required("level", Values.whole(least = 1, most = 20))
    val bonus = required("proficiencyBonus", Values.whole(least = 2))
    optional("features", Values.list(Values.contentId))
    optional("values", TEXTS)
    if (level != null && bonus != null) Unit else null
}

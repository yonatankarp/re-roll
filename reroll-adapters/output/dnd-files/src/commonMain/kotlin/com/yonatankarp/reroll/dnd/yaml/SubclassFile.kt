package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

private const val HIGHEST_LEVEL = 20

/**
 * A subclass read from its file: its name, its class, and its levels, one or more, each the features it grants at that
 * level of the class, and whether it is printed for the 2014 rules, kept to be read. One only some species take, spellcasting of its own, and what a
 * level asks, its slots and its scaling numbers are not played yet.
 */
internal fun readSubclass(item: Yaml): Decoded<SubclassEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    val characterClass = required("class", Values.contentId)
    val edition2014 = optional("edition", Values.oneOf(mapOf("2014" to true))) ?: false
    notPlayed("requires", "spellcasting")
    val levels = required("levels", Values.list(SUBCLASS_LEVEL, atLeastOne = true))
    if (id != null && name != null && characterClass != null && levels != null) {
        val grants = levels.groupBy({ it.first }, { it.second }).mapValues { (_, granted) -> granted.flatten() }
        SubclassEntry(id, replaces, library, name, characterClass, grants, edition2014)
    } else {
        null
    }
}

// A level of a subclass: the level of its class, and the features it grants there.
private val SUBCLASS_LEVEL: Reads<Pair<Level, List<ContentId>>> = Keys.map {
    val level = required("level", Values.whole(least = 1, most = HIGHEST_LEVEL))?.let(Level::of)
    val grants = optional("grants", Values.list(Values.contentId)).orEmpty()
    notPlayed("choices", "slots", "scaling")
    level?.let { it to grants }
}

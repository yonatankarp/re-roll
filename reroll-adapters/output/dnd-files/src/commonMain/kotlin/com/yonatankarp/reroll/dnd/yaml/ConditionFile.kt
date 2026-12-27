package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys

/**
 * A condition's entry, its glossary text: its name, book, page and text checked, and kept by its id and what it
 * replaces. One the rules build in (the fourteen conditions and Exhaustion, by name) is read in silence, since the rules hold its effects
 * themselves; any other is told whole as not played yet.
 */
internal fun readCondition(item: Yaml): Decoded<UnplayedEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val written = glossary()
    id?.takeIf { written }?.let {
        if (it.name !in BUILT_IN) tellWhole(it.kind)
        UnplayedEntry(it, replaces, library)
    }
}

// The names of the conditions the rules build in.
private val BUILT_IN = Words.conditions.keys + "exhaustion"

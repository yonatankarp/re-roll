package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A poison, which the rules do not play yet: its name, its cost in gold, how it is delivered, the first save DC its
 * text prints and its text, checked, and kept by its id.
 */
internal fun readPoison(item: Yaml): Decoded<UnplayedEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    val cost = required("costGp", Values.whole(least = 0))
    val delivery = required("delivery", Values.oneOf(listOf("contact", "ingested", "inhaled", "injury").associateWith { }))
    optional("dc", Values.whole())
    val text = required("text", Values.words)
    if (id != null && name != null && cost != null && delivery != null && text != null) UnplayedEntry(id, replaces, library) else null
}

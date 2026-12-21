package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

// The sizes a species may be, Tiny to Large, none of which the rules play yet.
private val SIZES = Words.sizes.slice(0..Words.sizes.indexOf("large")).toSet()

/**
 * A species read from its file: its name, its speed, its traits and what it asks, its text and its size, one of four, kept
 * to be read. Its creature type is not played yet.
 */
internal fun readSpecies(item: Yaml): Decoded<SpeciesEntry> = Keys.entry(item) {
    val (id, replaces) = base()
    val name = required("name", Values.words)
    val text = required("text", Values.words)
    notPlayed("creatureType")
    // The size is told as not played, and kept as written to be read.
    required("size", Values.oneOf(emptyMap<String, Unit>(), SIZES))
    val size = writtenText("size")
    val speed = required("speed", Values.whole())
    val traits = optional("traits", Values.list(Values.contentId)).orEmpty()
    val questions = optional("choices", Values.list(ORIGIN_QUESTION)).orEmpty()
    if (id != null && name != null && speed != null && text != null && size != null) {
        SpeciesEntry(id, replaces, name, speed, traits, questions, text, size)
    } else {
        null
    }
}

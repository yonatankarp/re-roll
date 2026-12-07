package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml

// The sizes a species may be, none of which the rules play yet.
private val SIZES = setOf("tiny", "small", "medium", "large")

/**
 * A species read from its file: its name, its speed, its traits and what it asks. Its creature type and its size, one of
 * four, are not played yet.
 */
internal fun readSpecies(item: Yaml): Decoded<SpeciesEntry> = Keys.entry(item) {
    val (id, replaces) = base()
    val name = required("name", Values.words)
    required("text", Values.words)
    notPlayed("creatureType")
    required("size", Values.oneOf(emptyMap<String, Unit>(), SIZES))
    val speed = required("speed", Values.whole())
    val traits = optional("traits", Values.list(Values.contentId)).orEmpty()
    val questions = optional("choices", Values.list(ORIGIN_QUESTION)).orEmpty()
    if (id != null && name != null && speed != null) SpeciesEntry(id, replaces, name, speed, traits, questions) else null
}

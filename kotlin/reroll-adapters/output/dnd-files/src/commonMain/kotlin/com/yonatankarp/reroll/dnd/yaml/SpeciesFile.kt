package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

// The sizes a species may be, Tiny to Large; a Tiny one is told as well, as the rules do not play its space yet.
private val SIZE = Values.oneOf(Words.sizes.slice(0..Words.sizes.indexOf("large")).associateWith { it }).toldFor(Words.unplayedSizes)

/**
 * A species read from its file: its name, its speed, its traits and what it asks, its text, its size, one of four,
 * which limits what pushes, shoves and grapples a character of it, and its creature type, Humanoid where none is
 * written, kept to be read and playing nothing yet.
 */
internal fun readSpecies(item: Yaml): Decoded<SpeciesEntry> = Keys.entry(item) {
    val (id, replaces) = base()
    val name = required("name", Values.words)
    val text = required("text", Values.words)
    val size = required("size", SIZE)
    val speed = required("speed", Values.whole())
    val creatureType = optional("creatureType", CREATURE_TYPE) ?: Monster.CreatureType.Humanoid
    val traits = optional("traits", Values.list(Values.contentId)).orEmpty()
    val questions = optional("choices", Values.list(ORIGIN_QUESTION)).orEmpty()
    if (id != null && name != null && speed != null && text != null && size != null) {
        SpeciesEntry(id, replaces, name, speed, traits, questions, text, size, creatureType)
    } else {
        null
    }
}

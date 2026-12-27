package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value

/**
 * What a spell's printed entry says: its [name], [level] (0 for a cantrip), [school] in lower case, the [classNames]
 * its header lists, its [castingTime], whether it is a [ritual], its [range], [components], its [duration] as an entry
 * writes it, and its [description], the rest of its lines run together.
 */
data class SpellFacts(
    val name: String,
    val level: Int,
    val school: String,
    val classNames: List<String>,
    val castingTime: String,
    val ritual: Boolean,
    val range: String,
    val components: String,
    val duration: Value,
    val description: String,
)

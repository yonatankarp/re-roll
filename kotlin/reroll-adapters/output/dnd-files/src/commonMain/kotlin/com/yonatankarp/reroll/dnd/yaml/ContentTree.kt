package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml

// Reading and remaking a content tree as its file writes it, where a value of another shape than asked for reads as
// none, so a spell's data is read and changed without a typed reader for every part of it.

/** The value under [key], or null when this is not a map or has no such key. */
internal operator fun Yaml?.get(key: String): Yaml? = when (this) {
    is Yaml.Mapping -> this[key]
    is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing, null -> null
}

/** The items of the list this is, or none when it is not a list. */
internal val Yaml?.items: List<Yaml>
    get() = when (this) {
        is Yaml.Sequence -> items
        is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing, null -> emptyList()
    }

/** The text this is, or null when it is not text. */
internal val Yaml?.text: String?
    get() = when (this) {
        is Yaml.Text -> text
        is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing, null -> null
    }

/** The number this is, or null when it is not a number. */
internal val Yaml?.number: Double?
    get() = when (this) {
        is Yaml.Number -> value
        is Yaml.Mapping, is Yaml.Sequence, is Yaml.Text, is Yaml.TrueOrFalse, Yaml.Nothing, null -> null
    }

/** The map this is, or an empty one when it is not a map. */
internal val Yaml?.map: Yaml.Mapping
    get() = when (this) {
        is Yaml.Mapping -> this
        is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing, null -> Yaml.Mapping.of(emptyList())
    }

/**
 * Whether this is set to something: a map or a list, text that is not empty, a number other than zero, or true. A
 * step's `addBonus: 0` or `addDice: ""` adds nothing, so it reads as unset.
 */
internal val Yaml?.isSet: Boolean
    get() = when (this) {
        is Yaml.Mapping, is Yaml.Sequence -> true
        is Yaml.Text -> text.isNotEmpty()
        is Yaml.Number -> value != 0.0 && !value.isNaN()
        is Yaml.TrueOrFalse -> value
        Yaml.Nothing, null -> false
    }

/** Whether this map has [key], whatever its value. */
internal fun Yaml.Mapping.has(key: String): Boolean = entries.any { it.first == key }

/** This map with [key] set to [value]: in its place where the map has it, else last. */
internal fun Yaml.Mapping.with(key: String, value: Yaml): Yaml.Mapping =
    if (has(key)) {
        Yaml.Mapping.of(entries.map { entry -> if (entry.first == key) key to value else entry })
    } else {
        Yaml.Mapping.of(entries + (key to value))
    }

/** This map with the value under [key] changed by [change], where it has one. */
internal fun Yaml.Mapping.changed(key: String, change: (Yaml) -> Yaml): Yaml.Mapping =
    this[key]?.let { with(key, change(it)) } ?: this

/** This map with each item of the list under [key] changed by [change], where it has one. */
internal fun Yaml.Mapping.eachChanged(key: String, change: (Yaml.Mapping) -> Yaml.Mapping): Yaml.Mapping =
    changed(key) { list -> Yaml.Sequence.of(list.items.map { change(it.map) }) }

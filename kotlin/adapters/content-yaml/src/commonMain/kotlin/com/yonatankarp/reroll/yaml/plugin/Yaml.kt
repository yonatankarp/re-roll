package com.yonatankarp.reroll.yaml.plugin

/**
 * A YAML document as a plugin's files are read: maps keep their keys in the order written, and of a scalar only its
 * value, if it is text, a number, or true or false, and its [shape] are kept. Nothing here names the YAML library, so
 * a rule system reads its entries from it without knowing that library. Only the YAML reader makes a map or a list,
 * each list for it alone, so none is copied.
 */
sealed interface Yaml {
    val shape: Shape

    class Mapping internal constructor(val entries: List<Pair<String, Yaml>>) : Yaml {
        override val shape: Shape get() = Shape.Map

        /** The value under [key], or null when the map has no such key. */
        operator fun get(key: String): Yaml? = entries.firstOrNull { it.first == key }?.second
    }

    class Sequence internal constructor(val items: List<Yaml>) : Yaml {
        override val shape: Shape get() = Shape.List
    }

    data class Text(val text: String) : Yaml {
        override val shape: Shape get() = Shape.Text
    }

    data class Number(val value: Double) : Yaml {
        override val shape: Shape
            get() = when {
                value.isNaN() -> Shape.NotANumber
                value == Double.POSITIVE_INFINITY -> Shape.Infinity
                value == Double.NEGATIVE_INFINITY -> Shape.MinusInfinity
                else -> Shape.Number
            }
    }

    data class TrueOrFalse(val value: Boolean) : Yaml {
        override val shape: Shape get() = Shape.TrueOrFalse
    }

    data object Nothing : Yaml {
        override val shape: Shape get() = Shape.Nothing
    }
}

/** The map this value is, or null when it is not one. */
internal fun Yaml.mapping(): Yaml.Mapping? = when (this) {
    is Yaml.Mapping -> this
    is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
}

/** The items of the list this value is, or null when it is not one. */
internal fun Yaml.sequence(): List<Yaml>? = when (this) {
    is Yaml.Sequence -> items
    is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
}

/** The text this value is, or null when it is not text. */
internal fun Yaml.text(): String? = when (this) {
    is Yaml.Text -> text
    is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
}

/** The number this value is, or null when it is not a number. */
internal fun Yaml.number(): Double? = when (this) {
    is Yaml.Number -> value
    is Yaml.Mapping, is Yaml.Sequence, is Yaml.Text, is Yaml.TrueOrFalse, Yaml.Nothing -> null
}

/** Whether this value is true, or null when it is neither true nor false. */
internal fun Yaml.trueOrFalse(): Boolean? = when (this) {
    is Yaml.TrueOrFalse -> value
    is Yaml.Mapping, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, Yaml.Nothing -> null
}

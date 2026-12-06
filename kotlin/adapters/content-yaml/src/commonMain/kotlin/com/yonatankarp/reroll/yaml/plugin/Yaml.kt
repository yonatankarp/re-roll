package com.yonatankarp.reroll.yaml.plugin

/**
 * A YAML document as a plugin's files are read: maps keep their keys in the order written, and of a scalar only its
 * text, if it is text, and its [shape] are kept. Nothing here names the YAML library, so a rule system reads its
 * entries from it without knowing that library. Only the YAML reader makes a map or a list, each list for it alone,
 * so none is copied.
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

    data object TrueOrFalse : Yaml {
        override val shape: Shape get() = Shape.TrueOrFalse
    }

    data object Nothing : Yaml {
        override val shape: Shape get() = Shape.Nothing
    }
}

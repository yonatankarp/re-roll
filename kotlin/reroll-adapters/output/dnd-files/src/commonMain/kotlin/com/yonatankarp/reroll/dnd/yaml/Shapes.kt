package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * The shapes a stat block prints, as far as they put its actions in reach. One printing none has every action in reach,
 * whatever shapes an action is printed for. A shape-changer starts in the first shape it prints and keeps it, since the
 * rules do not play its Shape-Shift, so an action printed for some of its shapes is in reach where that first is one of
 * them; a first shape with no name to read, for which its stat block is refused, puts none in reach.
 */
internal sealed interface Shapes {
    /** Whether an action printed for the shapes named [printedFor] is in reach. */
    fun reach(printedFor: List<String>): Boolean

    /** A stat block printing no shapes. */
    data object None : Shapes {
        override fun reach(printedFor: List<String>): Boolean = true
    }

    /** A shape-changer in its first shape, named [first], or with none to read. */
    class StartingIn(private val first: String?) : Shapes {
        override fun reach(printedFor: List<String>): Boolean = first != null && first in printedFor
    }

    companion object {
        /** The shapes a stat block prints, from its `shapes` as written. */
        fun of(written: Yaml?): Shapes = when (written) {
            null -> None
            is Yaml.Sequence -> StartingIn(nameOf(written.items.firstOrNull()))
            is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> StartingIn(null)
        }

        private fun nameOf(shape: Yaml?): String? = when (shape) {
            is Yaml.Mapping -> when (val name = shape["name"]) {
                is Yaml.Text -> name.text
                null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
            }
            null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
        }
    }
}

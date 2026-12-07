package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * How one value of a d6 item is read: the value written at a place, or null where nothing is, to what it says, or to
 * null with each thing wrong with it added to the flaws.
 */
internal typealias Reads<T> = (value: Yaml?, at: String, flaws: MutableList<Flaw>) -> T?

/** The ways a value of a d6 item is read, each telling what is wrong with it in the words its author is told. */
internal object Values {
    val text: Reads<String> = { value, at, flaws ->
        when (value) {
            is Yaml.Text -> value.text
            null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
                null.also { flaws += wrongShape(Shape.Text, value, at) }
        }
    }

    val contentId: Reads<ContentId> = { value, at, flaws ->
        text(value, at, flaws)?.let { ContentId.parse(it) ?: null.also { flaws += Flaw(at, Problem.NotContentId) } }
    }

    /**
     * A whole number from [least], up to [most] where given. A number past the largest whole number the game holds is
     * told so only where no bound of its own has refused it already.
     */
    fun whole(least: Int, most: Int? = null): Reads<Int> = { value, at, flaws ->
        val number = when (value) {
            is Yaml.Number -> value.value.takeIf { value.shape == Shape.Number }
            null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Text, is Yaml.TrueOrFalse, Yaml.Nothing -> null
        }
        val problem = when {
            number == null -> Problem.WrongShape(Shape.Number, value?.shape ?: Shape.Absent)
            number % 1.0 != 0.0 -> Problem.NotWhole
            number < least -> Problem.TooSmall(least)
            most != null && number > most -> Problem.TooBig(most)
            number > Int.MAX_VALUE -> Problem.AboveWhole
            else -> null
        }
        if (problem != null) null.also { flaws += Flaw(at, problem) } else number?.toInt()
    }

    /** The one of [options] named by the text written. */
    fun <T> oneOf(options: Map<String, T>): Reads<T> = { value, at, flaws ->
        val chosen = when (value) {
            is Yaml.Text -> options[value.text]
            null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
        }
        chosen ?: null.also { flaws += Flaw(at, Problem.NotOneOf(options.keys.toList())) }
    }

    /**
     * A list of items, each read by [item] at its place, of one item or more when [atLeastOne]. Empty text in its place
     * is told it is too short as well, as an empty list would be.
     */
    fun <T> list(item: Reads<T>, atLeastOne: Boolean = false): Reads<List<T>> = { value, at, flaws ->
        val before = flaws.size
        val read = when (value) {
            is Yaml.Sequence -> value.items.mapIndexedNotNull { place, each -> item(each, "$at.$place", flaws) }
                .also { if (atLeastOne && value.items.isEmpty()) flaws += Flaw(at, Problem.TooFew(1)) }
            is Yaml.Text -> null.also {
                flaws += wrongShape(Shape.List, value, at)
                if (atLeastOne && value.text.isEmpty()) flaws += Flaw(at, Problem.TooShort(1))
            }
            null, is Yaml.Mapping, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
                null.also { flaws += wrongShape(Shape.List, value, at) }
        }
        read.takeIf { flaws.size == before }
    }

    private fun wrongShape(expected: Shape, value: Yaml?, at: String) =
        Flaw(at, Problem.WrongShape(expected, value?.shape ?: Shape.Absent))
}

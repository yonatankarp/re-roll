package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.number
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text
import com.yonatankarp.reroll.yaml.plugin.trueOrFalse

/** How one value of a story file is read: the value written at a place, or null where nothing is, to what it says. */
internal typealias Reads<T> = (value: Yaml?, at: String) -> Got<T>

/**
 * The ways a value of a story file is read, each checking what a story's author is told of it, in their words and in
 * the order they are checked: first what the value is, and only for a value of the right kind the rules about it.
 */
internal object Read {
    /**
     * Text, of [least] characters or more, and of more than spaces when [words]. A list in its place is told how many
     * items it has as well, as text too short would be.
     */
    fun text(least: Int = 0, words: Boolean = false): Reads<String> = { value, at ->
        val text = value?.text()
        if (text == null) wrongShape(Shape.Text, value, at, tooShort(value, at, least))
        else gotUnless(
            listOfNotNull(
                tooShort(value, at, least),
                Flaw(at, Problem.Blank).takeIf { words && text.isNotEmpty() && text.isBlank() },
            ),
        ) { text }
    }

    /** Text that passes [check], or is told [problem] at its place. */
    fun <T> parsed(problem: Problem, check: (String) -> T?): Reads<T> = { value, at ->
        when (val text = text()(value, at)) {
            is Got.Flawed -> text
            is Got.Value -> check(text.value)?.let { Got.Value(it) } ?: flawed(at, problem)
        }
    }

    /**
     * A whole number from [least] to [most] where given, above 0 when [positive], and one the game can hold. A number
     * not whole is nothing more; one out of bounds is told each bound it is outside.
     */
    fun whole(least: Int? = null, most: Int? = null, positive: Boolean = false): Reads<Int> = { value, at ->
        val number = value?.number()
        when {
            number == null || value.shape != Shape.Number -> wrongShape(Shape.Number, value, at)
            number % 1.0 != 0.0 -> flawed(at, Problem.NotWhole)
            else -> gotUnless(
                listOfNotNull(
                    Flaw(at, Problem.AboveWhole).takeIf { number > Int.MAX_VALUE },
                    Flaw(at, Problem.BelowWhole).takeIf { number < Int.MIN_VALUE },
                    least?.let { Flaw(at, Problem.TooSmall(it)).takeIf { number < least } },
                    Flaw(at, Problem.NotPositive).takeIf { positive && number <= 0 },
                    most?.let { Flaw(at, Problem.TooBig(it)).takeIf { number > most } },
                ),
            ) { number.toInt() }
        }
    }

    /** An adventure's own name for one of its things. */
    val slug: Reads<Slug> = parsed(Problem.NotSlug, Slug::parse)

    val truth: Reads<Boolean> = { value, at ->
        value?.trueOrFalse()?.let { Got.Value(it) } ?: wrongShape(Shape.TrueOrFalse, value, at)
    }

    /** Anything at all, which must be written. */

    /** The library headings a story item names for the DM, each `<book>/<section id>` as R1's rules entries write them. */
    val library: Reads<List<String>> = list(item = text(least = 1))

    val anything: Reads<Yaml> = { value, at -> value?.let { Got.Value(it) } ?: flawed(at, Problem.Missing) }

    /** One of the [words]. */
    fun word(words: List<String>): Reads<String> = { value, at ->
        value?.text()?.takeIf { it in words }?.let { Got.Value(it) } ?: flawed(at, Problem.NotOneOf(words))
    }

    /**
     * A list of [least] items or more, each read by [item] at its place. Text in its place is told how long it is as
     * well, as a list too short would be.
     */
    fun <T> list(least: Int = 0, item: Reads<T>): Reads<List<T>> = { value, at ->
        val items = value?.sequence()
        if (items == null) wrongShape(Shape.List, value, at, tooShort(value, at, least))
        else {
            val got = items.mapIndexed { place, each -> item(each, placeOf(at, "$place")) }
            gotUnless(got.flatMap { it.flaws } + listOfNotNull(tooShort(value, at, least))) { got.map { it.read } }
        }
    }

    /**
     * A map from names that pass [named] to values read by [item], in the order written. A name may be empty, and
     * still has its place: `resources.` is the place of the empty name in `resources`.
     */
    fun <T> record(named: (String) -> Boolean = { true }, item: Reads<T>): Reads<List<Pair<String, T>>> = { value, at ->
        val map = value?.mapping()
        if (map == null) flawed(at, Problem.NotRecord(value?.shape ?: Shape.Absent))
        else {
            val got = map.entries.map { (name, each) ->
                val place = if (at.isEmpty()) name else "$at.$name"
                name to if (named(name)) item(each, place) else flawed(place, Problem.InvalidKey)
            }
            gotUnless(got.flatMap { it.second.flaws }) { got.map { (name, each) -> name to each.read } }
        }
    }

    /** A map of the keys [read] asks for and no other. */
    fun <T> map(read: Fields.() -> Got<T>): Reads<T> = { value, at ->
        value?.mapping()?.let { Fields(it, at).read() } ?: wrongShape(Shape.Map, value, at)
    }

    /** A map whose `kind` says which of [kinds] reads the rest. */
    fun <T> ofKind(kinds: Map<String, Fields.() -> Got<T>>): Reads<T> = { value, at ->
        val map = value?.mapping()
        val read = map?.get("kind")?.text()?.let(kinds::get)
        when {
            map == null -> wrongShape(Shape.Map, value, at)
            read == null -> flawed(placeOf(at, "kind"), Problem.NoSuchKind(kinds.keys.toList()))
            else -> Fields(map, at).apply { known("kind") }.read()
        }
    }

    /**
     * A value read the one of [ways] that reads it as what it asks for, with whatever flaws it finds; failing that,
     * or with more than one, nothing that can be told more closely. Of the ways of reading a story's parts, one that
     * reads a value whole is always the only one that does not stop, since each asks for keys the others refuse.
     */
    fun <T> either(vararg ways: Reads<T>): Reads<T> = { value, at ->
        ways.map { it(value, at) }.filterNot { it.stops }.singleOrNull() ?: flawed(at, Problem.InvalidInput)
    }

    private fun wrongShape(expected: Shape, value: Yaml?, at: String, also: Flaw? = null): Got<Nothing> =
        Got.Flawed(listOfNotNull(Flaw(at, Problem.WrongShape(expected, value?.shape ?: Shape.Absent)), also))

    // A length is asked of whatever has one, text or a list, whatever was asked for. Text is as long as the letters
    // it holds, a letter written in two halves counted once.
    private fun tooShort(value: Yaml?, at: String, least: Int): Flaw? {
        val text = value?.text()
        val items = value?.sequence()
        return when {
            text != null -> Flaw(at, Problem.TooShort(least)).takeIf { letters(text) < least }
            items != null -> Flaw(at, Problem.TooFew(least)).takeIf { items.size < least }
            else -> null
        }
    }

    private fun letters(text: String): Int =
        text.length - (1 until text.length).count { text[it].isLowSurrogate() && text[it - 1].isHighSurrogate() }
}

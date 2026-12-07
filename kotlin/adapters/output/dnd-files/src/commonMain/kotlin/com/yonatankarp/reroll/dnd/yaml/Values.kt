package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml

/** The ways a value of a D&D entry is read, each telling what is wrong with it in the words its author is told. */
internal object Values {
    val text: Reads<String> = { value, at, found ->
        when (value) {
            is Yaml.Text -> value.text
            null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
                null.also { found.flaws += wrongShape(Shape.Text, value, at) }
        }
    }

    /** Text with words in it, as a name: neither empty nor spaces only. */
    val words: Reads<String> = { value, at, found ->
        text(value, at, found)?.let { written ->
            when {
                written.isEmpty() -> null.also { found.flaws += Flaw(at, Problem.TooShort(1)) }
                written.isBlank() -> null.also { found.flaws += Flaw(at, Problem.Blank) }
                else -> written
            }
        }
    }

    val contentId: Reads<ContentId> = { value, at, found ->
        text(value, at, found)?.let { ContentId.parse(it) ?: null.also { found.flaws += Flaw(at, Problem.NotContentId) } }
    }

    val trueOrFalse: Reads<Boolean> = { value, at, found ->
        when (value) {
            is Yaml.TrueOrFalse -> value.value
            null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, Yaml.Nothing ->
                null.also { found.flaws += wrongShape(Shape.TrueOrFalse, value, at) }
        }
    }

    /** Dice as `2d6`, of a die the rules roll. */
    val dice: Reads<DiceExpression> = { value, at, found ->
        text(value, at, found)?.let { DiceExpression.parse(it) ?: null.also { found.flaws += Flaw(at, Problem.InvalidInput) } }
    }

    /** A whole number from [least], up to [most] where given. */
    fun whole(least: Int = Int.MIN_VALUE, most: Int? = null): Reads<Int> = { value, at, found ->
        val number = when (value) {
            is Yaml.Number -> value.value.takeIf { value.shape == Shape.Number }
            null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Text, is Yaml.TrueOrFalse, Yaml.Nothing -> null
        }
        val problem = when {
            number == null -> Problem.WrongShape(Shape.Number, value?.shape ?: Shape.Absent)
            number % 1.0 != 0.0 -> Problem.NotWhole
            least != Int.MIN_VALUE && number < least -> Problem.TooSmall(least)
            most != null && number > most -> Problem.TooBig(most)
            number > Int.MAX_VALUE -> Problem.AboveWhole
            number < Int.MIN_VALUE -> Problem.BelowWhole
            else -> null
        }
        if (problem != null) null.also { found.flaws += Flaw(at, problem) } else number?.toInt()
    }

    /** The one of [options] named by the text written. */
    fun <T> oneOf(options: Map<String, T>): Reads<T> = oneOf(options, emptySet())

    /**
     * The one of [options] named by the text written; one of [unplayed], which the content knows of but the rules do
     * not play, is told as a piece not played yet and read as nothing, without a flaw.
     */
    fun <T> oneOf(options: Map<String, T>, unplayed: Set<String>): Reads<T> = { value, at, found ->
        val written = when (value) {
            is Yaml.Text -> value.text
            null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
        }
        val chosen = written?.let(options::get)
        when {
            chosen != null -> chosen
            written != null && written in unplayed -> null.also { found.notPlayed += NotPlayedYet(at, written) }
            else -> null.also { found.flaws += Flaw(at, Problem.NotOneOf((options.keys + unplayed).toList())) }
        }
    }

    /**
     * A list of items, each read by [item] at its place, of one item or more when [atLeastOne]. An item read as nothing
     * without a flaw, a piece not played, is left out.
     */
    fun <T> list(item: Reads<T>, atLeastOne: Boolean = false): Reads<List<T>> = { value, at, found ->
        val before = found.flaws.size
        val read = when (value) {
            is Yaml.Sequence -> value.items.mapIndexedNotNull { place, each -> item(each, "$at.$place", found) }
                .also { if (atLeastOne && value.items.isEmpty()) found.flaws += Flaw(at, Problem.TooFew(1)) }
            null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
                null.also { found.flaws += wrongShape(Shape.List, value, at) }
        }
        read.takeIf { found.flaws.size == before }
    }

    /**
     * The value as it is written, once [reads] finds nothing wrong with it; what [reads] would tell as not played is
     * left to whoever reads the value's shape.
     */
    fun <T> checked(reads: Reads<T>): Reads<Yaml> = { value, at, found ->
        val scratch = Found()
        reads(value, at, scratch)
        found.flaws += scratch.flaws
        value.takeIf { scratch.flaws.isEmpty() }
    }

    private fun wrongShape(expected: Shape, value: Yaml?, at: String) =
        Flaw(at, Problem.WrongShape(expected, value?.shape ?: Shape.Absent))
}

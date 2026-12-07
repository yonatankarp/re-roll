package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem

/** What reading one value of a story file gave: what it says, when nothing is wrong with it, or each flaw in it. */
internal sealed interface Got<out T> {
    val flaws: List<Flaw>

    class Value<out T>(val value: T) : Got<T> {
        override val flaws: List<Flaw> get() = emptyList()
    }

    class Flawed(flaws: List<Flaw>) : Got<Nothing> {
        override val flaws: List<Flaw> = flaws.toList()

        init {
            require(this.flaws.isNotEmpty()) { "A value is flawed by something" }
        }
    }
}

/** Whether a flaw keeps the value from being of the kind asked for at all, so a reading that stops is passed over. */
internal val Got<*>.stops: Boolean get() = flaws.any { it.problem.stops }

/** What the value says. Only read where nothing is wrong with it. */
internal val <T> Got<T>.read: T
    get() = when (this) {
        is Got.Value -> value
        is Got.Flawed -> error("A flawed value says nothing: $flaws")
    }

internal fun <T, R> Got<T>.map(transform: (T) -> R): Got<R> = when (this) {
    is Got.Value -> Got.Value(transform(value))
    is Got.Flawed -> this
}

/** These flaws, or [value] when there are none. */
internal fun <T> gotUnless(flaws: List<Flaw>, value: () -> T): Got<T> =
    if (flaws.isEmpty()) Got.Value(value()) else Got.Flawed(flaws)

/** The place [key] in the value at [at]: `at.key`, or either alone when the other is empty. */
internal fun placeOf(at: String, key: String): String = listOf(at, key).filter { it.isNotEmpty() }.joinToString(".")

/** A value with one flaw: [problem] at [at]. */
internal fun flawed(at: String, problem: Problem): Got<Nothing> = Got.Flawed(listOf(Flaw(at, problem)))

package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** How long a spell, or what it leaves on a creature, lasts, as its file writes it. */
internal sealed interface Lasts {
    /** It is over at once. */
    data object Instant : Lasts

    /** While its caster keeps Concentration, for [minutes] at most. */
    data class Concentration(val minutes: Double) : Lasts

    /** For [minutes], whatever its caster does. */
    data class Minutes(val minutes: Double) : Lasts

    /** Until a moment of the fight, as `yourNextTurnStart`. */
    data class Until(val moment: String) : Lasts

    /** As its words say, as "Until dispelled". */
    data object Described : Lasts
}

private val MOMENTS = listOf("yourNextTurnStart", "yourNextTurnEnd", "itsNextTurnStart", "itsNextTurnEnd", "turnEnd", "rest", "longRest")
    .associateWith { it }

/** A duration: `instantaneous`, or a map of Concentration and minutes, a moment it lasts until, minutes, or words. */
internal val LASTS: Reads<Lasts> = { value, at, found ->
    when (value) {
        is Yaml.Text -> Values.oneOf(mapOf("instantaneous" to Lasts.Instant))(value, at, found)
        is Yaml.Mapping -> LASTING(value, at, found)
        null, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            null.also { found.flaws += Flaw(at, Problem.WrongShape(Shape.Map, value?.shape ?: Shape.Absent)) }
    }
}

private val LASTING: Reads<Lasts> = Keys.map {
    when {
        has("concentration") -> {
            val held = required("concentration", Values.trueOrFalse)
            if (held == false) refuse("concentration", Problem.NotOneOf(listOf("true")))
            val minutes = required("minutes", NUMBER)
            minutes?.takeIf { held == true }?.let(Lasts::Concentration)
        }
        has("until") -> required("until", Values.oneOf(MOMENTS))?.let(Lasts::Until)
        has("minutes") -> required("minutes", NUMBER)?.let(Lasts::Minutes)
        else -> required("text", Values.text)?.let { Lasts.Described }
    }
}

/** A number of minutes as whole minutes of a fight, at least one, or null when it is not. */
internal fun wholeMinutes(minutes: Double): Int? = minutes.takeIf { it % 1.0 == 0.0 && it >= 1 && it <= Int.MAX_VALUE }?.toInt()

/** Any number, whole or not. */
internal val NUMBER: Reads<Double> = { value, at, found ->
    when (value) {
        is Yaml.Number -> value.value.takeIf { value.shape == Shape.Number }
            ?: null.also { found.flaws += Flaw(at, Problem.WrongShape(Shape.Number, value.shape)) }
        null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Text, is Yaml.TrueOrFalse, Yaml.Nothing ->
            null.also { found.flaws += Flaw(at, Problem.WrongShape(Shape.Number, value?.shape ?: Shape.Absent)) }
    }
}

package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Challenge
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Reads

// A stat block's challenge rating, written as a number: 0, 0.125, 0.25 or 0.5 below 1, else a whole number up to the
// highest printed. Anything else is refused at its place.
internal val CHALLENGE: Reads<Challenge> = { value, at, found ->
    val number = when (value) {
        is Yaml.Number -> value.value.takeIf { value.shape == Shape.Number }
        null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Text, is Yaml.TrueOrFalse, Yaml.Nothing -> null
    }
    val problem = when {
        number == null -> Problem.WrongShape(Shape.Number, value?.shape ?: Shape.Absent)
        number < 0.0 -> Problem.TooSmall(0)
        number < 1.0 && number !in Challenge.BELOW_ONE -> Problem.NotOneOf(Challenge.BELOW_ONE.map(::written))
        number >= 1.0 && number % 1.0 != 0.0 -> Problem.NotWhole
        number > Challenge.HIGHEST -> Problem.TooBig(Challenge.HIGHEST)
        else -> null
    }
    if (problem != null) null.also { found.flaws += Flaw(at, problem) } else number?.let(::Challenge)
}

// A rating as a stat block's file writes it, 0 for none and 0.125 for 1/8.
private fun written(rating: Double): String = if (rating % 1.0 == 0.0) rating.toInt().toString() else rating.toString()

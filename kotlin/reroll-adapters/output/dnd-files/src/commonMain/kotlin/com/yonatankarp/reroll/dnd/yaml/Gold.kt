package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values
import kotlin.math.floor

/** Money as an adventure writes it: in gold pieces, each 100 copper, up to the most coins can count. */
internal object Gold {
    /** Whole gold pieces, from [least]. */
    fun whole(least: Int): Reads<Coins> = { value, at, found ->
        Values.whole(least, MOST_GOLD)(value, at, found)?.let { Coins.of(it * COPPER) }
    }

    /** A price in gold pieces, 0 or more and not always whole: so many copper pieces, rounded to the nearest, a half up. */
    val price: Reads<Coins> = { value, at, found ->
        val number = when (value) {
            is Yaml.Number -> value.value.takeIf { value.shape == Shape.Number }
            null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Text, is Yaml.TrueOrFalse, Yaml.Nothing -> null
        }
        val problem = when {
            number == null -> Problem.WrongShape(Shape.Number, value?.shape ?: Shape.Absent)
            number < 0 -> Problem.TooSmall(0)
            number > MOST_GOLD -> Problem.TooBig(MOST_GOLD)
            else -> null
        }
        if (problem != null) {
            null.also { found.flaws += Flaw(at, problem) }
        } else {
            number?.let { Coins.of(floor(it * COPPER + HALF).toInt()) }
        }
    }

    private const val COPPER = 100
    private const val MOST_GOLD = Int.MAX_VALUE / COPPER
    private const val HALF = 0.5
}

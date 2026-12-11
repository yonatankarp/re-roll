package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** Whom a spell reaches, as the rules play it. */
internal sealed interface Aim {
    /** Its caster alone. */
    data object Itself : Aim

    /** Up to [count] creatures of one [side] within [feet]. */
    class Creatures(val count: Int, val side: Spell.Side, val feet: Int) : Aim

    /** The foes of its caster's choice in a sphere of [radius] feet round a point within [feet]. */
    class Area(val radius: Int, val feet: Int) : Aim
}

/** The feet of a touch, and the least a spell reaches. */
internal const val TOUCH = 5

private val SIDES = mapOf("enemy" to Spell.Side.Foes, "ally" to Spell.Side.Allies)

private val SHAPES = setOf("cone", "cube", "line", "emanation", "wall", "ring")

/**
 * A spell's targeting: itself, creatures of a side within a range, or a sphere of foes of the caster's choice. Every other
 * way of picking creatures, any other area, and an area that also catches the caster's own side are told.
 */
internal val AIM: Reads<Aim> = { value, at, found ->
    val form = when (value) {
        is Yaml.Mapping -> when {
            value["self"] != null -> ITSELF
            value["area"] != null -> AREA
            else -> CREATURES
        }
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> CREATURES
    }
    form(value, at, found)
}

private val ITSELF: Reads<Aim> = Keys.map {
    val itself = required("self", Values.trueOrFalse)
    if (itself == false) refuse("self", Problem.NotOneOf(listOf("true")))
    Aim.Itself.takeIf { itself == true }
}

private val CREATURES: Reads<Aim> = Keys.map {
    val count = required("creatures", Values.whole(least = 1))
    val feet = required("range", SPELL_RANGE)
    val side = required("side", Values.oneOf(SIDES, setOf("any")))
    val other = tells {
        notPlayed(
            "creaturesBy", "creaturesPlus", "creatureTypes", "targetConditions", "diedWithin", "diedWithinRounds", "maxSize",
            "afflicted",
        )
        notPlayedWhenTrue("dead", "dust", "bloodied", "swimmers", "downed", "reach")
    }
    if (count != null && feet != null && side != null && !other) Aim.Creatures(count, side, feet) else null
}

private val AREA: Reads<Aim> = Keys.map {
    val radius = required("area", SPHERE)
    val feet = required("range", SPELL_RANGE)
    val foes = required("side", Values.oneOf(mapOf("enemy" to Unit), setOf("ally")))
    val chosen = optional("choice", Values.trueOrFalse) == true
    val other = tells {
        notPlayed("creatureTypes", "targetConditions", "afflicted")
        notPlayedWhenTrue("bloodied")
    }
    when {
        radius == null || feet == null || foes == null || other -> null
        chosen -> Aim.Area(radius, feet)
        // An area that is not of the caster's choice catches its own side too.
        else -> tellWhole("area")
    }
}

private val SPHERE: Reads<Int> = Keys.map {
    val sphere = required("shape", Values.oneOf(mapOf("sphere" to Unit), SHAPES))
    val radius = required("radius", NUMBER)
    val wide = tells { notPlayed("width") }
    val feet = radius?.let(::feet)
    if (radius != null && feet == null) tellAt("radius", "radius")
    feet?.takeIf { sphere != null && !wide }
}

/**
 * A range: a touch, or a number of feet, at least a touch's and whole. A range of the caster itself, as an area
 * spreads from, and a number the rules cannot measure on the grid, are told.
 */
internal val SPELL_RANGE: Reads<Int> = { value, at, found ->
    when (value) {
        is Yaml.Text -> Values.oneOf(mapOf("touch" to TOUCH), setOf("self"))(value, at, found)
        is Yaml.Number -> NUMBER(value, at, found)?.let { number ->
            feet(number) ?: null.also { found.notPlayed += NotPlayedYet(at, "range") }
        }
        null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.TrueOrFalse, Yaml.Nothing ->
            null.also { found.flaws += Flaw(at, Problem.WrongShape(Shape.Number, value?.shape ?: Shape.Absent)) }
    }
}

// A whole number of feet, at least a touch's.
private fun feet(number: Double): Int? = number.takeIf { it % 1.0 == 0.0 && it >= TOUCH && it <= Int.MAX_VALUE }?.toInt()

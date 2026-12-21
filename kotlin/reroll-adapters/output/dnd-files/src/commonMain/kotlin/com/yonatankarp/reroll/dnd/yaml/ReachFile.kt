package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

private val SIDES = mapOf("ally" to Side.Ally, "enemy" to Side.Foe)

// The side of the creatures an activation reaches.
private enum class Side { Ally, Foe }

/**
 * Whom an activation reaches, as the rules play it: the one using it, one creature of its side or one foe within a
 * number of feet, or Bloodied creatures of its side, up to a count, within a number of feet. An area, a range of 0 feet
 * or of a word, and every other way of picking creatures, is told as not played.
 */
internal val REACH: Reads<Feature.Activation.Reach> = { value, at, found ->
    val form = when (value) {
        is Yaml.Mapping -> when {
            value["self"] != null -> SELF
            value["area"] != null -> AREA
            else -> CREATURES
        }
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> CREATURES
    }
    form(value, at, found)
}

private val SELF: Reads<Feature.Activation.Reach> = Keys.map {
    val itself = required("self", Values.trueOrFalse)
    if (itself == false) refuse("self", Problem.NotOneOf(listOf("true")))
    Feature.Activation.Reach.Itself.takeIf { itself == true }
}

// An area is not played yet: told whole, its keys left unchecked.
private val AREA: Reads<Feature.Activation.Reach> = Keys.map {
    leaveTheRest()
    tellWhole("area")
}

private val CREATURES: Reads<Feature.Activation.Reach> = Keys.map {
    val count = required("creatures", Values.whole(least = 1))
    val feet = when (val range = written("range")) {
        is Yaml.Text -> null.also { notPlayed("range") }
        // A range of 0 feet reaches no farther than the user's own space.
        is Yaml.Number -> if (range.value == 0.0) null.also { notPlayed("range") } else required("range", ANY_RANGE)
        null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.TrueOrFalse, Yaml.Nothing -> required("range", ANY_RANGE)
    }
    val side = required("side", Values.oneOf(SIDES, setOf("any")))
    val bloodied = optional("bloodied", Values.trueOrFalse) == true
    notPlayed(*KnownKeys.creatures)
    notPlayedWhenTrue(*KnownKeys.creaturesWhenTrue.without("bloodied"))
    val reach = if (count != null && feet != null && side != null) reachOf(count, feet, side, bloodied) else null
    if (count != null && feet != null && side != null && reach == null) tellWhole("creatures")
    reach?.takeIf { allPlayed }
}

private val ANY_RANGE = Values.whole(least = 1)

private fun reachOf(count: Int, feet: Int, side: Side, bloodied: Boolean): Feature.Activation.Reach? = when {
    bloodied -> Feature.Activation.Reach.BloodiedAllies(feet, count).takeIf { side == Side.Ally }
    count != 1 -> null
    else -> when (side) {
        Side.Ally -> Feature.Activation.Reach.Ally(feet)
        Side.Foe -> Feature.Activation.Reach.Foe(feet)
    }
}

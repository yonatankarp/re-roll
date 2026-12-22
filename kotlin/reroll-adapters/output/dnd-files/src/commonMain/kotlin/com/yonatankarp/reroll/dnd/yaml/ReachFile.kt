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
 * Whom an activation reaches, as the rules play it: the one using it, one creature of its side (another than the user
 * with `notSelf`) or one foe within a number of feet, or Bloodied creatures of its side, up to a count, within a number
 * of feet. An area, a range of 0 feet or of a word, `notSelf` on any other reach, and every other way of picking
 * creatures, is told as not played.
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

/**
 * Whom a stat block's attack reaches, as [REACH] reads it, and whether it may not target a creature its user grapples
 * (`notGrappledByUser`), as a giant crocodile's Tail spares the one its Bite holds.
 */
internal val ATTACK_REACH: Reads<AttackReach> = { value, at, found ->
    if (value is Yaml.Mapping && value["self"] == null && value["area"] == null) {
        SPARING(value, at, found)
    } else {
        REACH(value, at, found)?.let { AttackReach(it, sparesItsGrappled = false) }
    }
}

/** Whom a stat block's attack reaches, and whether it spares a creature its user grapples. */
internal class AttackReach(val reach: Feature.Activation.Reach, val sparesItsGrappled: Boolean)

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
    val notSelf = optional("notSelf", Values.trueOrFalse) == true
    creatures("notSelf", notSelf = notSelf)
}

private val SPARING: Reads<AttackReach> = Keys.map {
    val spares = optional("notGrappledByUser", Values.trueOrFalse) == true
    creatures("notGrappledByUser")?.let { AttackReach(it, spares) }
}

// Creatures of a side within a range, each option in [read] read already; another than the user with [notSelf].
private fun Keys.creatures(vararg read: String, notSelf: Boolean = false): Feature.Activation.Reach? {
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
    notPlayedWhenTrue(*KnownKeys.creaturesWhenTrue.without("bloodied", *read))
    val reach = if (count != null && feet != null && side != null) reachOf(count, feet, side, bloodied, notSelf) else null
    if (count != null && feet != null && side != null && reach == null) tellWhole("creatures")
    // Only one creature of the user's side is kept from being the user.
    if (notSelf && reach != null && reach !is Feature.Activation.Reach.Ally) tellAt("notSelf", "notSelf")
    return reach?.takeIf { allPlayed }
}

private val ANY_RANGE = Values.whole(least = 1)

private fun reachOf(count: Int, feet: Int, side: Side, bloodied: Boolean, notSelf: Boolean): Feature.Activation.Reach? = when {
    bloodied -> Feature.Activation.Reach.BloodiedAllies(feet, count).takeIf { side == Side.Ally }
    count != 1 -> null
    else -> when (side) {
        Side.Ally -> Feature.Activation.Reach.Ally(feet, notSelf)
        Side.Foe -> Feature.Activation.Reach.Foe(feet)
    }
}

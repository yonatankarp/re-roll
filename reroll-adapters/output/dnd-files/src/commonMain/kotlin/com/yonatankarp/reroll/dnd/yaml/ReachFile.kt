package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.creature.size.Size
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
 * number of feet, or Bloodied creatures of its side, up to a count, within a number of feet, each of them only one its
 * user sees where it says `seen`; a stat block's attack or save also up to a count of foes ([SAVE_REACH]). An area, a range of 0 feet
 * or of a word, and every other way of picking creatures, is told as not played.
 */
internal val REACH: Reads<Feature.Activation.Reach> = reach { CREATURES }

/** Whom a feature's way of being used reaches, as [REACH] reads it, a range of `touch` reaching 5 feet. */
internal val FEATURE_REACH: Reads<Feature.Activation.Reach> = reach { TOUCHED }

/**
 * Whom a stat block's action that forces a save reaches, as [REACH] reads it, and also up to a count of foes within a
 * number of feet, each other one within some feet of the first where it says `within`, as Chain Lightning's leaps.
 */
internal val SAVE_REACH: Reads<SaveReach> = { value, at, found ->
    if (value is Yaml.Mapping && value["self"] == null && value["area"] == null) {
        UP_TO(value, at, found)
    } else {
        REACH(value, at, found)?.let { SaveReach(it, count = 1, within = null) }
    }
}

/** Whom a stat block's save action reaches: its first foe's [reach], up to [count] foes, the others within [within] feet of the first. */
internal class SaveReach(val reach: Feature.Activation.Reach, val count: Int, val within: Int?)

// The creatures form is looked up as each value is read, as it is declared after the readers made of it.
private fun reach(creatures: () -> Reads<Feature.Activation.Reach>): Reads<Feature.Activation.Reach> = { value, at, found ->
    val form = when (value) {
        is Yaml.Mapping -> when {
            value["self"] != null -> SELF
            value["area"] != null -> AREA
            else -> creatures()
        }
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> creatures()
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

/** Whom a feature used on a hit reaches, as [REACH] reads creatures, and the largest it may be (`maxSize`), if written. */
internal val SIZED_REACH: Reads<SizedReach> = Keys.map {
    val largest = optional("maxSize", Values.oneOf(Words.sizeOf))
    creatures(read = arrayOf("maxSize"))?.let { SizedReach(it.reach, largest) }
}

/** Whom a feature used on a hit reaches, and the largest it may be. */
internal class SizedReach(val reach: Feature.Activation.Reach, val largest: Size?)

private val SELF: Reads<Feature.Activation.Reach> = Keys.map {
    val itself = required("self", Values.trueOrFalse)
    if (itself == false) refuse("self", Problem.NotOneOf(listOf("true")))
    // shortcut: `seen` on a reach of its user alone is told, never played, until a self reach that checks sight is wanted.
    notPlayedWhenTrue("seen")
    Feature.Activation.Reach.Itself.takeIf { itself == true && allPlayed }
}

// An area is not played yet: told whole, its keys left unchecked.
private val AREA: Reads<Feature.Activation.Reach> = Keys.map {
    leaveTheRest()
    tellWhole("area")
}

private val CREATURES: Reads<Feature.Activation.Reach> = Keys.map { creatures()?.reach }

private val TOUCHED: Reads<Feature.Activation.Reach> = Keys.map { creatures(touch = true)?.reach }

private val UP_TO: Reads<SaveReach> = Keys.map {
    val within = optional("within", ANY_RANGE)
    creatures(read = arrayOf("within"), upToFoes = true)?.let { SaveReach(it.reach, it.count, within) }
}

private val SPARING: Reads<AttackReach> = Keys.map {
    val spares = optional("notGrappledByUser", Values.trueOrFalse) == true
    // shortcut: a stat block's attack at up to two or more foes is made at one of them (weaker than printed); upgrade
    // when an attack is made at each of its foes in turn.
    creatures(read = arrayOf("notGrappledByUser"), upToFoes = true)?.let { AttackReach(it.reach, spares) }
}

// Creatures reached, as read: the [reach] of the first, and up to [count] of them.
private class Counted(val reach: Feature.Activation.Reach, val count: Int)

// Creatures of a side within a range, each option in [read] read already; with [touch], a range of `touch` is 5 feet;
// with [upToFoes], also a count of foes above one, as a stat block's attack or save at up to that many.
private fun Keys.creatures(touch: Boolean = false, read: Array<String> = emptyArray(), upToFoes: Boolean = false): Counted? {
    val count = required("creatures", Values.whole(least = 1))
    val feet = when (val range = written("range")) {
        is Yaml.Text -> if (touch && range.text == TOUCH_RANGE) TOUCH_FEET.also { required("range", Values.text) } else null.also { notPlayed("range") }
        // A range of 0 feet reaches no farther than the user's own space.
        is Yaml.Number -> if (range.value == 0.0) null.also { notPlayed("range") } else required("range", ANY_RANGE)
        null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.TrueOrFalse, Yaml.Nothing -> required("range", ANY_RANGE)
    }
    val side = required("side", Values.oneOf(SIDES, setOf("any")))
    val bloodied = optional("bloodied", Values.trueOrFalse) == true
    val notSelf = optional("notSelf", Values.trueOrFalse) == true
    // Only the creatures its user can see, as Divine Spark's "another creature you can see".
    val seen = optional("seen", Values.trueOrFalse) == true
    notPlayed(*KnownKeys.creatures.without(*read))
    notPlayedWhenTrue(*KnownKeys.creaturesWhenTrue.without("bloodied", *read))
    // shortcut: a cause of death kept from reaching the dead is told, as the dead (`dead`) are, until a stat block or
    // feature reaches the dead; read first, so a cause the rules don't know refuses the content.
    if (optional("notDiedOf", NOT_DIED_OF) != null) tellAt("notDiedOf", "notDiedOf")
    val reach = if (count != null && feet != null && side != null) reachOf(count, feet, side, bloodied, notSelf, seen, upToFoes) else null
    if (count != null && feet != null && side != null && reach == null) tellWhole("creatures")
    return reach?.takeIf { allPlayed }?.let { Counted(it, if (it is Feature.Activation.Reach.Foe) checkNotNull(count) else 1) }
}

private val ANY_RANGE = Values.whole(least = 1)

private const val TOUCH_RANGE = "touch"

// A touch reaches a creature beside the one touching.
private const val TOUCH_FEET = 5

private fun reachOf(count: Int, feet: Int, side: Side, bloodied: Boolean, notSelf: Boolean, seen: Boolean, upToFoes: Boolean): Feature.Activation.Reach? = when {
    bloodied -> Feature.Activation.Reach.BloodiedAllies(feet, count, notSelf, seen).takeIf { side == Side.Ally }
    count != 1 && !(upToFoes && side == Side.Foe) -> null
    else -> when (side) {
        Side.Ally -> Feature.Activation.Reach.Ally(feet, notSelf, seen)
        Side.Foe -> Feature.Activation.Reach.Foe(feet, seen)
    }
}

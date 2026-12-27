package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** A Parry's activation as read: the [bonus] it adds to Armor Class, and whether only against a [melee] attack. */
internal class ParryActivation(val bonus: Int, val melee: Boolean)

/**
 * The activation of a stat block's Reaction that raises its Armor Class against a hit, as a Parry: it costs the Reaction
 * alone, it is set off by an attack roll hitting the monster (`trigger: { hitByAttack: true }`), only a melee one where it
 * writes `melee: true`, it targets the monster itself, and it adds the `bonus` of its one effect (`kind: acAgainstHit`)
 * to its Armor Class against that attack, dealing no damage. Every other piece of its trigger, another effect beside it
 * (as a Riposte's attack back or a teleport), and every other key an activation may write is told, and nothing plays.
 */
internal val PARRY_ACTIVATION: Reads<ParryActivation> = Keys.map {
    // Its cost, the Reaction alone, is what picked it out as a Parry ([parries]).
    required("cost", ANYTHING)
    val melee = required("trigger", HIT_TRIGGER)
    required("targeting", ITS_OWN)
    val bonus = required("resolution", RAISED_AGAINST_THE_HIT)
    notPlayed(*KnownKeys.activation.without("trigger"))
    bonus?.takeIf { allPlayed }?.let { melee?.let { ParryActivation(bonus, it) } }
}

/**
 * Whether an action as written is a Reaction that raises its monster's Armor Class against a hit: it costs the Reaction
 * alone, and one of its effects adds to Armor Class against the attack (`kind: acAgainstHit`).
 */
internal fun parries(activation: Yaml?): Boolean {
    val written = activation as? Yaml.Mapping ?: return false
    val cost = (written["cost"] as? Yaml.Sequence)?.items?.singleOrNull() as? Yaml.Text
    val effects = ((written["resolution"] as? Yaml.Mapping)?.get("effects") as? Yaml.Sequence)?.items.orEmpty()
    return cost?.text == "reaction" && effects.any { ((it as? Yaml.Mapping)?.get("kind") as? Yaml.Text)?.text == "acAgainstHit" }
}

// Being hit by an attack roll, and whether only by a melee one; any other piece of a trigger is told.
private val HIT_TRIGGER: Reads<Boolean> = Keys.map {
    val hit = optional("hitByAttack", Values.trueOrFalse) == true
    val melee = optional("melee", Values.trueOrFalse) == true
    notPlayed(*KnownKeys.trigger.without("hitByAttack", "melee"))
    if (!hit) tellWhole("trigger")
    melee.takeIf { hit && allPlayed }
}

// Whether a stat block's Reaction targets the monster itself, written `self: true`; any other target, as a Riposte's
// attacker, is told, and nothing of it read.
internal val ITS_OWN: Reads<Boolean> = Keys.map {
    val itself = written("self") == Yaml.TrueOrFalse(true) && !has("creatures")
    if (itself) {
        required("self", Values.trueOrFalse)
    } else {
        leaveTheRest()
        tellWhole("targeting")
    }
}

// What a Parry does: no damage, and the one effect adding its bonus to Armor Class against the hit.
private val RAISED_AGAINST_THE_HIT: Reads<Int> = kinded(
    mapOf(
        "automatic" to {
            val bonuses = required("effects", Values.list(RAISED_AC, atLeastOne = true))
            notPlayed("damage", "burst")
            if (bonuses != null && bonuses.size > 1) tellAt("effects", "effects")
            bonuses?.singleOrNull()?.takeIf { allPlayed }
        },
    ),
    KnownKinds.resolutions,
)

// One effect adding to Armor Class against the attack; any other kind is told.
private val RAISED_AC: Reads<Int> = kinded(
    mapOf("acAgainstHit" to { required("bonus", Values.whole(least = 1)) }),
    KnownKinds.effects,
)

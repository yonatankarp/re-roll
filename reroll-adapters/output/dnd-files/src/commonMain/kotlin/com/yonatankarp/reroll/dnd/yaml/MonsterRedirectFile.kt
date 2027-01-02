package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * The activation of a stat block's Reaction that hands an attack on to an ally, as a goblin boss's Redirect Attack: it
 * costs the Reaction alone, it is set off by a creature making an attack roll against the monster (`trigger: { attacked:
 * true }`), it targets the monster itself, and its one effect swaps it with a Small or Medium ally within 5 feet, who
 * becomes the attack's target (`kind: redirect`). A swap only with a creature it has Charmed (`charmed: true`), any other
 * piece of its trigger or cost, another effect beside it, and every other key an activation may write is told, and
 * nothing plays: true where it plays.
 */
internal val REDIRECT_ACTIVATION: Reads<Boolean> = Keys.map {
    val cost = required("cost", Values.list(REACTION_OR_A_USE))
    if (cost != null && cost.any { it.pool != null }) tellAt("cost", "cost")
    required("trigger", ATTACKED)
    required("targeting", ITS_OWN)
    required("resolution", REDIRECTED)
    notPlayed(*KnownKeys.activation.without("trigger"))
    allPlayed
}

/** Whether an action as written is a Reaction whose effects hand an attack on to an ally (`kind: redirect`). */
internal fun redirects(activation: Yaml?): Boolean {
    val written = activation as? Yaml.Mapping ?: return false
    val effects = ((written["resolution"] as? Yaml.Mapping)?.get("effects") as? Yaml.Sequence)?.items.orEmpty()
    return effects.any { ((it as? Yaml.Mapping)?.get("kind") as? Yaml.Text)?.text == "redirect" }
}

// A creature making an attack roll against the monster; any other piece of a trigger is told.
private val ATTACKED: Reads<Unit> = Keys.map {
    val attacked = optional("attacked", Values.trueOrFalse) == true
    notPlayed(*KnownKeys.trigger.without("attacked"))
    if (!attacked) tellWhole("trigger")
}

// What a redirect does: no damage, and the one swap; a swap only with a charmed creature, and any effect beside it, told.
private val REDIRECTED: Reads<Unit> = kinded(
    mapOf(
        "automatic" to {
            val effects = required("effects", Values.list(REDIRECT, atLeastOne = true))
            notPlayed("damage", "burst")
            if (effects != null && effects.size != 1) tellAt("effects", "effects")
        },
    ),
    KnownKinds.resolutions,
)

private val REDIRECT: Reads<Unit> = kinded(
    mapOf(
        "redirect" to {
            if (optional("charmed", Values.trueOrFalse) == true) tellAt("charmed", "charmed")
        },
    ),
    KnownKinds.effects,
)

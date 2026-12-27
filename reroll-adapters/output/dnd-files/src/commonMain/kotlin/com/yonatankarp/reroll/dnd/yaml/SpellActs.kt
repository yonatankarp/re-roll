package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml

// What an effect may do for a spell to act: heal or ward, change a creature's numbers or conditions, fill a place, call
// up or change a creature, move one or slow its fall, or mend, raise or restore one between fights.
private val ACTING = setOf(
    "heal", "hitDieHeal", "tempHp", "modifier", "removeCondition", "cure", "dispel", "zone", "polymorph", "summon",
    "commandFamiliar", "counter", "extraAction", "reduceDamage", "acAgainstHit", "teleport", "forcedMove", "slowFall",
    "weaponAttack", "randomAction", "copySpell", "createItems", "untilLongRest", "repose", "transference",
    "reincarnate", "clone",
)

// Being deafened or grappled is a condition a spell may give that acts on nothing by itself.
private val IDLE_CONDITIONS = setOf("deafened", "grappled")

/**
 * Whether a spell's [activation], as its file writes it, does something, played or not: it has a resolution that
 * [doesSomething]. A spell with no activation only tells.
 */
internal fun acts(activation: Yaml?): Boolean =
    activation["resolution"]?.let { doesSomething(it, ACTING - TOLD_TRIGGERS) } ?: false

// Effects whose only trigger is told (falling), so a spell with them is never cast; it doesn't act for offers and draws.
// shortcut: slowFall doesn't act while Feather Fall's falls trigger is told; it acts once falling plays (D40).
private val TOLD_TRIGGERS = setOf("slowFall")

/**
 * Whether a [resolution], as a file writes it, does anything in a fight, played or not: it deals damage, or one of its
 * effects acts (those an automatic resolution has, those on a hit or a miss of an attack, or on a failed or a made
 * save). An effect acts when it heals or wards, changes a creature's numbers or conditions (any condition but being
 * deafened or grappled), fills a place, calls up or changes a creature, moves one or slows its fall, clears exhaustion,
 * or mends, raises or restores one between fights. A spell whose resolution does nothing would only waste a slot in a fight.
 */
fun doesSomething(resolution: Yaml): Boolean = doesSomething(resolution, ACTING)

private fun doesSomething(resolution: Yaml, acting: Set<String>): Boolean {
    if (resolution["damage"].items.isNotEmpty()) return true
    val effects = when (resolution["kind"].text) {
        "automatic" -> resolution["effects"].items
        "attack" -> resolution["onHit"].items + resolution["onMiss"].items
        else -> resolution["onFail"].items + resolution["onSuccess"].items
    }
    return effects.any { effect ->
        val kind = effect["kind"].text
        kind in acting ||
            (kind == "exhaustion" && effect["clear"] == Yaml.TrueOrFalse(true)) ||
            (kind == "applyCondition" && effect["condition"].text !in IDLE_CONDITIONS)
    }
}

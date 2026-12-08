package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml

// What an effect may do for a spell to act: heal or ward, change a creature's numbers or conditions, fill a place, call
// up or change a creature, move one, or mend, raise or restore one between fights.
private val ACTING = setOf(
    "heal", "hitDieHeal", "tempHp", "modifier", "removeCondition", "cure", "dispel", "zone", "polymorph", "summon",
    "commandFamiliar", "counter", "extraAction", "reduceDamage", "acAgainstHit", "teleport", "forcedMove",
    "weaponAttack", "randomAction", "copySpell", "createItems", "untilLongRest", "repose", "transference",
    "reincarnate", "clone",
)

// Being deafened or grappled is a condition a spell may give that acts on nothing by itself.
private val IDLE_CONDITIONS = setOf("deafened", "grappled")

/**
 * Whether a spell's [activation], as its file writes it, does something, played or not: its resolution deals damage, or
 * one of its effects (those an automatic resolution has, those on a hit or a miss of an attack, or on a failed or a
 * made save) acts. A spell with no activation only tells.
 */
internal fun acts(activation: Yaml?): Boolean {
    val resolution = activation["resolution"] ?: return false
    if (resolution["damage"].items.isNotEmpty()) return true
    val effects = when (resolution["kind"].text) {
        "automatic" -> resolution["effects"].items
        "attack" -> resolution["onHit"].items + resolution["onMiss"].items
        else -> resolution["onFail"].items + resolution["onSuccess"].items
    }
    return effects.any { effect ->
        val kind = effect["kind"].text
        kind in ACTING ||
            (kind == "exhaustion" && effect["clear"] == Yaml.TrueOrFalse(true)) ||
            (kind == "applyCondition" && effect["condition"].text !in IDLE_CONDITIONS)
    }
}

private operator fun Yaml?.get(key: String): Yaml? = when (this) {
    is Yaml.Mapping -> this[key]
    is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing, null -> null
}

private val Yaml?.items: List<Yaml>
    get() = when (this) {
        is Yaml.Sequence -> items
        is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing, null -> emptyList()
    }

private val Yaml?.text: String?
    get() = when (this) {
        is Yaml.Text -> text
        is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing, null -> null
    }

package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A stat block's action that forces a saving throw, as the rules play it: it costs the action (and a use of one pool
 * besides, where it is of limited use), at one foe within a number of feet, a save of one ability against the DC printed
 * (`dc.base`, with nothing added), damage on a failure, rolled once, and on a success half of it (`onSuccessDamage:
 * half`) or none. Whatever else a failure or a success does (`onFail`, `onSuccess`) is told effect by effect, by its
 * kind (a modifier's by its modifier's kind), and leaves the action out, as does every other piece the rules do not play
 * (an area or any other targeting, `edges`, `advantage`, a damage type picked on each use, a cost but the action), each
 * told: a save is never played with a piece missing, which could play stronger than printed.
 */
internal val SAVE_ACTIVATION: Reads<ReadSave> = Keys.map {
    val cost = required("cost", Values.list(COST_PART))
    val reach = required("targeting", REACH)
    val save = required("resolution", SAVE)
    notPlayed(*KnownKeys.activation)
    val pools = cost?.mapNotNull { it.pool }.orEmpty()
    val turns = cost?.mapNotNull { it.turn }.orEmpty()
    val action = cost?.takeIf { turns == listOf(Feature.Activation.Cost.Action) && pools.size <= 1 && turns.size + pools.size == it.size }
    // A cost of parts each read, other than the action alone, is told as a whole; a part told already says enough.
    if (cost != null && action == null && cost.size == partsOf(written("cost"))) tellAt("cost", "cost")
    val feet = when (reach) {
        is Feature.Activation.Reach.Foe -> reach.feet
        null -> null
        Feature.Activation.Reach.Itself, is Feature.Activation.Reach.Ally, is Feature.Activation.Reach.BloodiedAllies ->
            tellAt("targeting", "targeting")
    }
    if (action != null && feet != null && save != null) ReadSave(feet, save, pools.singleOrNull()) else null
}

/** A save action as read: how far it reaches, the save it forces, and the pool a use of it spends, if any. */
internal class ReadSave(val feet: Int, val save: Monster.Save, val pool: Pool?)

/** Whether an activation as written resolves by a saving throw (`resolution.kind: save`). */
internal fun resolvesBySave(activation: Yaml?): Boolean {
    val kind = ((activation as? Yaml.Mapping)?.get("resolution") as? Yaml.Mapping)?.get("kind")
    return (kind as? Yaml.Text)?.text == "save"
}

private val SAVE: Reads<Monster.Save> = kinded(
    mapOf(
        "save" to {
            val ability = required("ability", Values.oneOf(Words.abilities))
            val dc = required("dc", PRINTED_DC)
            val damage = optional("damage", Values.list(PICKED_DEALT)).orEmpty()
            if (damage.any { it.types.isNotEmpty() }) tellAt("damage", "types")
            val halved = optional("onSuccessDamage", Values.oneOf(mapOf("half" to true, "none" to false), setOf("full"))) ?: false
            optional("onFail", TOLD_BY_KIND)
            optional("onSuccess", TOLD_BY_KIND)
            notPlayed("edges", "hpAtMost", "slayAtMost", "chosen", "damageWithin", "burst", "fissure")
            notPlayedWhenTrue("advantage", "willing", "heard")
            // A save that deals no damage and does nothing else told is told by its damage, so it is never left out unsaid.
            if (damage.isEmpty() && allPlayed) tellAt("damage", "damage")
            if (ability != null && dc != null && damage.isNotEmpty() && allPlayed) Monster.Save(ability, dc, damage, halved) else null
        },
    ),
    KnownKinds.resolutions,
)

// The DC a stat block prints: a whole number, at least 1, with nothing added to it, which is told.
private val PRINTED_DC: Reads<Dc> = Keys.map {
    val base = optional("base", Values.whole())
    notPlayed("add", "min")
    when {
        base == null -> tellWhole("dc")
        base < 1 -> refuse("base", Problem.TooSmall(1))
        allPlayed -> Dc.of(base)
        else -> null
    }
}

// What a failure or a success does besides the damage: each effect told at its place by its kind, a modifier by its
// modifier's kind, as no such effect of a stat block's save plays yet.
private val TOLD_BY_KIND: Reads<Unit> = { value, at, found ->
    when (value) {
        is Yaml.Sequence -> value.items.forEachIndexed { place, effect ->
            found.notPlayed += NotPlayedYet("$at.$place", kindOf(effect) ?: at.substringAfterLast('.'))
        }
        null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            found.flaws += Flaw(at, Problem.WrongShape(Shape.List, value?.shape ?: Shape.Absent))
    }
    Unit
}

private fun kindOf(effect: Yaml): String? {
    val written = effect as? Yaml.Mapping ?: return null
    val kind = (written["kind"] as? Yaml.Text)?.text
    val modifier = ((written["modifier"] as? Yaml.Mapping)?.get("kind") as? Yaml.Text)?.text
    return if (kind == "modifier" && modifier != null) modifier else kind
}

package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A damage cut's activation as read: the [amount] it cuts a hit's damage by, whether only against a [ranged] attack,
 * the types of damage it is set off by ([against], empty for any), the [pool] a use of it spends, if any, and how many
 * pieces of it were told while the cut still plays ([leftOff]: a throw back, which is not played yet).
 */
internal class DamageCutActivation(val amount: Amount, val ranged: Boolean, val against: Set<DamageType>, val pool: Pool?, val leftOff: Int)

/**
 * The activation of a stat block's Reaction that cuts the damage of a hit, as Deflect Missile: it costs the Reaction and
 * at most one use of a pool, it is set off by an attack roll hitting the monster (`trigger: { hitByAttack: true }`), only
 * a ranged one where it writes `ranged: true`, and only one that deals a type of damage `damagedBy` lists, where it lists
 * any; it targets the monster itself, and its one effect (`kind: reduceDamage`) cuts the damage by its `amount`. Its
 * `deflect`, the missile thrown back once the damage is cut to nothing, is told while the cut plays. Every other piece
 * of its trigger, another effect beside it, halving in place of cutting, and every other key an activation may write is
 * told, and nothing plays.
 */
internal val DAMAGE_CUT_ACTIVATION: Reads<DamageCutActivation> = Keys.map {
    val toldBefore = told
    val pools = required("cost", Values.list(REACTION_OR_A_USE))?.mapNotNull { it.pool }
    if (pools != null && pools.size > 1) tellAt("cost", "cost")
    val trigger = required("trigger", RANGED_HIT_TRIGGER)
    required("targeting", ITS_OWN)
    val cut = required("resolution", CUT_FROM_THE_HIT)
    notPlayed(*KnownKeys.activation.without("trigger"))
    val leftOff = cut?.deflects ?: 0
    if (cut == null || trigger == null || told - toldBefore != leftOff) {
        null
    } else {
        DamageCutActivation(cut.amount, trigger.first, trigger.second, pools?.singleOrNull(), leftOff)
    }
}

/**
 * Whether an action as written is a Reaction that cuts the damage of a hit: it costs the Reaction, with nothing else but
 * uses of pools, and one of its effects cuts damage (`kind: reduceDamage`).
 */
internal fun cutsDamage(activation: Yaml?): Boolean {
    val written = activation as? Yaml.Mapping ?: return false
    val cost = (written["cost"] as? Yaml.Sequence)?.items.orEmpty()
    val reaction = cost.filterIsInstance<Yaml.Text>().map { it.text } == listOf("reaction")
    val rest = cost.filter { it !is Yaml.Text }.all { (it as? Yaml.Mapping)?.get("resource") != null }
    val effects = ((written["resolution"] as? Yaml.Mapping)?.get("effects") as? Yaml.Sequence)?.items.orEmpty()
    return reaction && rest && effects.any { ((it as? Yaml.Mapping)?.get("kind") as? Yaml.Text)?.text == "reduceDamage" }
}

// One part of a damage cut's cost: the Reaction, or a use of a pool, its `count` told.
internal class CostSpent(val pool: Pool?)

internal val REACTION_OR_A_USE: Reads<CostSpent> = { value, at, found ->
    when (value) {
        is Yaml.Mapping -> Keys.map {
            val pool = required("resource", POOL)
            notPlayed("count")
            pool?.let(::CostSpent)
        }(value, at, found)
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            Values.oneOf(mapOf("reaction" to CostSpent(null)))(value, at, found)
    }
}

// Being hit by an attack roll, whether only by a ranged one, and the types of damage that set it off (empty for any);
// any other piece of a trigger is told.
internal val RANGED_HIT_TRIGGER: Reads<Pair<Boolean, Set<DamageType>>> = Keys.map {
    val hit = optional("hitByAttack", Values.trueOrFalse) == true
    val ranged = optional("ranged", Values.trueOrFalse) == true
    val against = optional("damagedBy", Values.list(Values.oneOf(Words.damageTypes), atLeastOne = true)).orEmpty().toSet()
    notPlayed(*KnownKeys.trigger.without("hitByAttack", "ranged", "damagedBy"))
    if (!hit) tellWhole("trigger")
    (ranged to against).takeIf { hit && allPlayed }
}

// A cut as read: its amount, and how many throws back beside it were told (0 or 1).
internal class ReadCut(val amount: Amount, val deflects: Int)

// What a damage cut does: no damage, and the one effect cutting the hit's.
internal val CUT_FROM_THE_HIT: Reads<ReadCut> = kinded(
    mapOf(
        "automatic" to {
            val cuts = required("effects", Values.list(CUT, atLeastOne = true))
            notPlayed("damage", "burst")
            if (cuts != null && cuts.size > 1) tellAt("effects", "effects")
            cuts?.singleOrNull()
        },
    ),
    KnownKinds.resolutions,
)

// One effect cutting damage by its amount, its throw back told; halving in place of it, and any other kind, is told.
private val CUT: Reads<ReadCut> = kinded(
    mapOf(
        "reduceDamage" to {
            if (optional("halve", Values.trueOrFalse) == true) {
                leaveTheRest()
                tellAt("halve", "halve")
            } else {
                val amount = required("amount", AMOUNT)
                // shortcut: the missile thrown back once the damage is cut to nothing (`deflect`) is told and not
                // thrown, weaker than printed; upgrade when a Reaction's attack back plays.
                val deflects = if (has("deflect")) 1 else 0
                notPlayed("deflect")
                amount?.let { ReadCut(it, deflects) }
            }
        },
    ),
    KnownKinds.effects,
)

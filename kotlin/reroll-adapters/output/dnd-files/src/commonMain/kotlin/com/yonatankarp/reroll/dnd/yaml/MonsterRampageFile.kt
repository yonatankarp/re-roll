package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.Rampage
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** A Rampage as its printed action reads: how often it is used, and the name of the attack it makes. */
internal class ReadRampage(val uses: Monster.Action.Uses.PerDay, val makes: String)

/** A Rampage's activation as read: the pool a use of it spends, and the name of the attack it makes. */
internal class RampageActivation(val pool: Pool, val makes: String)

/**
 * The activation of a stat block's action set off by its damage, as a gnoll warrior's Rampage: it costs the Bonus
 * Action and a use of one pool, it is set off right after the monster deals damage to a creature already Bloodied
 * (`trigger: { afterDamage: alreadyBloodied }`), it targets the monster itself, and it moves the monster up to half its
 * Speed (`move: halfSpeed`) and makes the attack the stat block prints by the name `makes`. Any other cost is told, as is
 * every other key an activation may write.
 */
internal val RAMPAGE_ACTIVATION: Reads<RampageActivation> = Keys.map {
    val cost = required("cost", Values.list(COST_PART))
    required("trigger", AFTER_DAMAGE)
    required("targeting", ITSELF)
    val makes = required("resolution", RAMPAGE)
    notPlayed(*KnownKeys.activation.without("trigger"))
    val pools = cost?.mapNotNull { it.pool }.orEmpty()
    val turns = cost?.mapNotNull { it.turn }.orEmpty()
    val bonus = cost?.takeIf { turns == listOf(Feature.Activation.Cost.BonusAction) && pools.size == 1 && it.size == 2 }
    // A cost of parts each read, other than the Bonus Action and one pool, is told as a whole; a part told already says enough.
    if (cost != null && bonus == null && cost.size == partsOf(written("cost"))) tellAt("cost", "cost")
    pools.singleOrNull()?.takeIf { bonus != null }?.let { pool -> makes?.let { RampageActivation(pool, it) } }
}

/**
 * The stat block's Rampage among its [printed] actions: the first that plays, making the attack of the name it gives
 * that plays and is used every turn; one naming no such attack, and each after the first, is told.
 */
internal fun Keys.rampageOf(printed: List<PrintedRead>): Rampage? {
    val rampages = printed.withIndex().mapNotNull { (place, read) -> read.rampage?.let { place to it } }
    rampages.drop(1).forEach { (place, _) -> tellAt("actions.$place", "rampage") }
    val (place, rampage) = rampages.firstOrNull() ?: return null
    val made = printed.indexOfFirst { read ->
        val action = read.printed as? Monster.Action
        action != null && action.name == rampage.makes && action.uses == null
    }
    return if (made < 0) tellAt("actions.$place.activation.resolution.makes", "makes") else Rampage(rampage.uses, made)
}

/** Whether an action as written is set off by its monster's damage: its activation's trigger writes `afterDamage`. */
internal fun setOffByDamage(activation: Yaml?): Boolean = triggerOf(activation)?.get("afterDamage") != null

/** Whether an action as written is set off by its monster's kill: its activation's trigger writes `afterKill`. */
internal fun setOffByAKill(activation: Yaml?): Boolean = triggerOf(activation)?.get("afterKill") != null

private fun triggerOf(activation: Yaml?): Yaml.Mapping? = (activation as? Yaml.Mapping)?.get("trigger") as? Yaml.Mapping

// Right after the monster deals damage to a creature that was Bloodied before it, the one occasion read.
private val AFTER_DAMAGE: Reads<Unit> = Keys.map { required("afterDamage", Values.oneOf(mapOf("alreadyBloodied" to Unit))) }

// The monster itself, written `self: true`.
private val ITSELF: Reads<Unit> = Keys.map {
    val itself = required("self", Values.trueOrFalse)
    if (itself == false) refuse("self", Problem.NotOneOf(listOf("true")))
    Unit.takeIf { itself == true }
}

// A move of up to half its Speed, then the attack it names.
private val RAMPAGE: Reads<String> = kinded(
    mapOf(
        "rampage" to {
            required("move", Values.oneOf(mapOf("halfSpeed" to Unit)))
            required("makes", PRINTED_NAME)
        },
    ),
    KnownKinds.resolutions,
)

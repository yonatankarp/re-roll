package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** Whether an action as written lands with no attack roll and no save: its resolution's kind is `automatic`. */
internal fun resolvesWithoutARoll(activation: Yaml?): Boolean {
    val kind = ((activation as? Yaml.Mapping)?.get("resolution") as? Yaml.Mapping)?.get("kind")
    return (kind as? Yaml.Text)?.text == "automatic"
}

/**
 * A stat block's action that lands with no attack roll and no save, as the rules play it: costing the action or the
 * Bonus Action alone, or with a use of one pool besides, and doing one thing at one creature. Damage alone, at one foe
 * within a number of feet (each of its `projectiles` dealing all of it); one heal of an amount, at one creature of its
 * side within a number of feet or touch (`notSelf` keeping the user out); or a pull straight toward the user (`forcedMove`
 * of `feet`, `direction: toward`), at one foe within a number of feet that the user's action it names holds Restrained
 * (`targetConditions: [restrained]` and `afflicted`). Anything else, and any piece the rules do not play, is told and
 * leaves the action out.
 */
internal val SURE_ACTIVATION: Reads<ReadSure> = Keys.map {
    val cost = required("cost", Values.list(COST_PART))
    val does = required("resolution", SURE)
    val projectiles = if (does is SureDoes.Deals) optional("projectiles", Values.whole(least = 1)) else null
    var notSelf = false
    val feet = when (does) {
        is SureDoes.Pull -> required("targeting", PULLED)?.let { (feet, heldBy) -> feet to heldBy }
        is SureDoes.Deals, is SureDoes.Heal, null -> required("targeting", FEATURE_REACH)?.let { reach ->
            when (reach) {
                is Feature.Activation.Reach.Foe -> if (reach.seen) tellAt("targeting.seen", "seen") else (reach.feet to null).takeIf { does is SureDoes.Deals }
                is Feature.Activation.Reach.Ally -> if (reach.seen) {
                    tellAt("targeting.seen", "seen")
                } else {
                    (reach.feet to null).takeIf { does is SureDoes.Heal }.also { notSelf = reach.notSelf }
                }
                Feature.Activation.Reach.Itself, is Feature.Activation.Reach.BloodiedAllies -> null
            } ?: if (does != null) tellAt("targeting", "targeting") else null
        }
    }
    notPlayed(*KnownKeys.activation.without(*if (does is SureDoes.Deals) arrayOf("projectiles") else emptyArray()))
    val pools = cost?.mapNotNull { it.pool }.orEmpty()
    val turns = cost?.mapNotNull { it.turn }.orEmpty()
    val turn = turns.singleOrNull()?.takeIf { pools.size <= 1 && turns.size + pools.size == cost?.size }
    if (cost != null && cost.size == partsOf(written("cost")) && turn !in SURE_COSTS) tellAt("cost", "cost")
    val reached = feet ?: return@map null
    if (does == null || turn !in SURE_COSTS || !allPlayed) return@map null
    val (reach, heldBy) = reached
    ReadSure(
        when (does) {
            is SureDoes.Deals -> Monster.SureAction.Does.Deals(reach, does.damage, projectiles ?: 1)
            is SureDoes.Heal -> Monster.SureAction.Does.Heal(reach, does.amount, notSelf)
            is SureDoes.Pull -> Monster.SureAction.Does.Pull(reach, does.feet, checkNotNull(heldBy) { "A pull names its holding action" })
        },
        bonusAction = turn == Feature.Activation.Cost.BonusAction,
        pool = pools.singleOrNull(),
    )
}

/** A sure action as read: what it does, whether it takes the Bonus Action, and the pool a use of it spends, if any. */
internal class ReadSure(val does: Monster.SureAction.Does, val bonusAction: Boolean, val pool: Pool?)

// The parts of a turn a sure action may cost alone.
private val SURE_COSTS = setOf(Feature.Activation.Cost.Action, Feature.Activation.Cost.BonusAction)

// What a sure action's resolution does, before whom it reaches is known.
private sealed interface SureDoes {
    class Deals(val damage: List<Damage>) : SureDoes

    class Heal(val amount: Amount) : SureDoes

    class Pull(val feet: Int) : SureDoes
}

// A resolution of kind `automatic`: its damage alone, or one effect, a heal or a pull, and no damage. Every other effect,
// and damage beside an effect, is told.
private val SURE: Reads<SureDoes> = Keys.map {
    required("kind", Values.oneOf(mapOf("automatic" to Unit)))
    val written = (written("effects") as? Yaml.Sequence)?.items.orEmpty().size
    val dealt = (written("damage") as? Yaml.Sequence)?.items.orEmpty().size
    // Any other shape is told whole unread, as its effects may be written in shapes only their own readers know.
    if (!(written == 0 && dealt > 0) && !(written == 1 && dealt == 0)) {
        leaveTheRest()
        return@map tellWhole("automatic")
    }
    val damage = optional("damage", Values.list(DEALT)).orEmpty()
    val effects = optional("effects", Values.list(SURE_EFFECT)).orEmpty()
    when {
        !allPlayed -> null
        written == 0 -> SureDoes.Deals(damage)
        else -> effects.singleOrNull()
    }
}

private val SURE_EFFECT: Reads<SureDoes> = kinded(
    mapOf(
        "heal" to {
            // Every other piece of a heal is not played on a stat block's action; beside one, its amount is left unread.
            notPlayed("halfMax", "divided", "half", "pool", "creatureTypes", "full", "perSlot")
            val heal: SureDoes? = if (allPlayed) required("amount", AMOUNT)?.let(SureDoes::Heal) else null.also { notPlayed("amount") }
            heal
        },
        "forcedMove" to {
            val feet = required("feet", Values.whole(least = PULL_LEAST))
            val toward = required("direction", Values.oneOf(mapOf("toward" to Unit), setOf("away", "random")))
            notPlayed("maxSize")
            if (feet != null && toward != null && allPlayed) SureDoes.Pull(feet) else null
        },
    ),
    KnownKinds.effects,
)

private const val PULL_LEAST = 5

// One foe within a number of feet that the user's action named `afflicted` holds Restrained, `targetConditions:
// [restrained]`: the feet and that action's name. A creature it must see is read as one it sees, as every pull's is.
private val PULLED: Reads<Pair<Int, String>> = Keys.map {
    val count = required("creatures", Values.whole(least = 1))
    if (count != null && count != 1) tellAt("creatures", "creatures")
    val feet = required("range", Values.whole(least = 1))
    required("side", Values.oneOf(mapOf("enemy" to Unit)))
    val held = optional("targetConditions", Values.list(Values.oneOf(mapOf("restrained" to Condition.Restrained)), atLeastOne = true))
    val heldBy = optional("afflicted", PRINTED_NAME)
    // A pull of any foe, held by nothing the stat block prints, is told.
    if (held == null || heldBy == null) tellWhole("targeting")
    notPlayed(*KnownKeys.creatures.without("targetConditions", "afflicted"))
    notPlayedWhenTrue(*KnownKeys.creaturesWhenTrue)
    // The rules pull only a foe its user sees, so one it must see is read as written.
    optional("seen", Values.trueOrFalse)
    if (held != null && held.size != 1) tellAt("targetConditions", "targetConditions")
    if (feet != null && heldBy != null && held?.size == 1 && allPlayed) feet to heldBy else null
}

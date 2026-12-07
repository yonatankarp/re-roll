package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * A way of using a feature on a turn, as the rules play it: what it costs (the action, the Bonus Action or neither,
 * and a use of a pool), its label, whom it reaches and what it does. An activation with any piece the rules do not play
 * is left out whole, and each piece told; so is one whose effects make none of the uses the rules know: healing, healing
 * shared out, damage on a failed save, one more action, or Steady Aim's Advantage and standing still before moving.
 */
internal val ACTIVATION: Reads<Feature.Activation> = Keys.map {
    val cost = required("cost", Values.list(COST_PART))
    val unmoved = optional("unmoved", Values.trueOrFalse) == true
    val label = optional("label", Values.words)
    val reaches = required("targeting", REACH)
    val resolved = required("resolution", RESOLUTION)
    notPlayed(
        "trigger", "carrying", "minSlot", "whileIn", "afterAction", "beforeAction", "afterBonusAction", "afterCast",
        "bloodied", "oncePerTurn", "withShield", "weaponDie", "withExtraAttack", "weaponDamage", "emptyHanded", "withAttack",
        "endsAffliction", "oneTarget", "transfers", "keepsHidden", "selfEffects", "alsoSelf", "alsoAllies", "dismisses",
        "teleportAfter", "userEffects", "while", "whileAspect", "outOfCombat", "projectiles", "distinct", "minLevel",
        "afterTargets", "afterUse", "anchor", "growsBy", "siphon", "remark", "area", "areas", "shapes", "table",
    )
    val turn = cost?.let(::turnCost)
    val pools = cost.orEmpty().mapNotNull { it.pool }
    if (cost != null && (turn == null || pools.size > 1)) notPlayed("cost")
    val effect = resolved?.let { effectOf(it, unmoved) }
    if (resolved != null && effect == null) notPlayed("resolution")
    if (turn != null && reaches != null && effect != null && allPlayed) {
        Feature.Activation(turn, pools.singleOrNull(), effect, label, reaches)
    } else {
        null
    }
}

// One part of what an activation costs: a part of the turn, or a use of a pool.
internal class CostPart(val turn: Feature.Activation.Cost?, val pool: Pool?)

private val TURN_PARTS = mapOf(
    "action" to CostPart(Feature.Activation.Cost.Action, null),
    "bonusAction" to CostPart(Feature.Activation.Cost.BonusAction, null),
)

internal val COST_PART: Reads<CostPart> = { value, at, found ->
    when (value) {
        is Yaml.Mapping -> Keys.map {
            if (has("gold")) {
                notPlayed("gold")
                null
            } else {
                val pool = required("resource", POOL)
                notPlayed("count")
                pool?.let { CostPart(null, it) }?.takeIf { allPlayed }
            }
        }(value, at, found)
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            Values.oneOf(TURN_PARTS, setOf("reaction", "slot"))(value, at, found)
    }
}

// The part of the turn a cost takes: the one written, or none; two are not played.
private fun turnCost(parts: List<CostPart>): Feature.Activation.Cost? {
    val turns = parts.mapNotNull { it.turn }
    return when (turns.size) {
        0 -> Feature.Activation.Cost.Free
        1 -> turns.single()
        else -> null
    }
}

// What the resolution's effects make together, if they make one the rules know.
private fun effectOf(resolved: Resolved, unmoved: Boolean): Feature.Activation.Effect? = when (resolved) {
    is Resolved.Save -> resolved.effect.takeUnless { unmoved }
    is Resolved.Effects -> {
        val leaves = resolved.leaves
        val single = leaves.singleOrNull()
        when {
            unmoved -> Feature.Activation.Effect.SteadyAim.takeIf { leaves == listOf(Leaf.NextAttackAdvantage, Leaf.NoMoving) }
            single is Leaf.Heal -> single.effect
            single == Leaf.ExtraAction -> Feature.Activation.Effect.ExtraAction
            else -> null
        }
    }
}

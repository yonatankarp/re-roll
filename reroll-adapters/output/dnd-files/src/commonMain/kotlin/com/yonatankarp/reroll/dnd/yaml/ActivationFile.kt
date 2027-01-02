package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A way of using a feature, as the rules play it: on a turn, with what it costs (the action, the Bonus Action or
 * neither, and a use of a pool, or its `count` of uses; `magic` for an action that is the Magic action), its label, the
 * pool of another feature it is used `insteadOf` once that pool is spent, whom it reaches and what it does; or, right after Initiative is rolled at
 * no cost, swapping Initiative with an ally, as Alert's. An activation with any piece the rules do not play is left out
 * whole, and each piece told; so is one whose effects make none of the uses the rules know: healing, healing shared
 * out, damage on a failed save, one more action, or Steady Aim's Advantage and standing still before moving. An Unarmed
 * Strike plays only with Martial Arts' gate written ([striking]). Any other
 * trigger is told. Changes that last some minutes of a fight, as Rage's, are played together when they last the same
 * minutes, with the end of the user's Concentration written after them; those that spend a rage are extended turn by
 * turn, as a Rage is, and they alone play ending early when the user is Incapacitated. Changes until the user's next
 * turn starts play free, on the user, once a turn and before its action, as Reckless Attack's.
 */
internal val ACTIVATION: Reads<UsedFeature> = Keys.map {
    if (written("trigger").isAFoesHit()) return@map rollingAgain()
    if (written("trigger").isAfterAnyHit()) return@map riding()
    if (written("trigger").isHitByAnAttack()) return@map dodging()
    // shortcut: a trigger of damage about to land (`before`), as Stone's Endurance's, is told: a Reaction is offered only
    // once damage has landed. Upgrade when the hit is cut into damage rolled and damage dealt (#310 D31d).
    if (written("trigger").isDamaged()) return@map strikingBack()
    written("trigger").ownRollsBefore()?.let { rolls -> return@map lucky(rolls) }
    if (written("trigger").isAttacked() && written("cost").isOnePool()) return@map lucky(setOf(ATTACKED))
    val atInitiative = written("trigger").isAtInitiative()
    if (atInitiative) required("trigger", ANYTHING) else notPlayed("trigger")
    val cost = required("cost", Values.list(FEATURE_COST_PART))
    val unmoved = optional("unmoved", Values.trueOrFalse) == true
    val label = optional("label", Values.words)
    val insteadOf = optional("insteadOf", POOL)
    val reaches = required("targeting", FEATURE_REACH)
    val resolved = required("resolution", RESOLUTION)
    val unarmored = optional("armor", Values.oneOf(mapOf("none" to Unit))) != null
    val monkWeapons = optional("wielding", Values.oneOf(mapOf("monkWeapon" to Unit))) != null
    val decided = resolved is Resolved.Effects && resolved.leaves.isNotEmpty() && resolved.leaves.all { it is Leaf.UntilNextTurn } &&
        decidedBeforeTheAction(cost, reaches)
    notPlayed(*KnownKeys.activation.without("trigger", "unmoved", "label", "insteadOf", *if (decided) DECIDED else emptyArray()))
    // Another feature's pool is stood in for only by a use on a turn of the kind read below.
    if (atInitiative || resolved == Resolved.Strike) notPlayed("insteadOf")
    if (atInitiative) return@map swapping(cost, reaches, resolved)
    if (resolved == Resolved.Strike) return@map striking(cost, reaches, unarmored && monkWeapons, unmoved, label)
    if (has("armor") || has("wielding")) notPlayed("armor", "wielding")
    val turn = cost?.let(::turnCost)
    val spends = cost.orEmpty().mapNotNull { part -> part.pool?.let { Feature.Activation.Spend(it, part.count) } }
    // The same pool written twice is not played.
    if (cost != null && (turn == null || spends.map { it.pool }.distinct().size < spends.size)) notPlayed("cost")
    val effect = resolved?.let { effectOf(it, unmoved, spends.singleOrNull()?.pool, decided) }
    // Tactics a feature gives are played with the Bonus Action alone, and only on its user; getting something back and
    // gaining Temporary Hit Points, on its user alone.
    if (effect is Feature.Activation.Effect.Tactics && turn != null && turn != Feature.Activation.Cost.BonusAction) notPlayed("cost")
    val onItselfAlone = effect is Feature.Activation.Effect.Tactics || effect is Feature.Activation.Effect.Regain ||
        effect is Feature.Activation.Effect.TempHp
    if (onItselfAlone && reaches != null && reaches != Feature.Activation.Reach.Itself) {
        notPlayed("targeting")
    }
    // A change that ends early when its user is Incapacitated plays only as a Rage, which such a user cannot keep up.
    if (effect is Feature.Activation.Effect.Lasting && !effect.extended && resolved is Resolved.Effects) {
        resolved.leaves.forEachIndexed { index, leaf ->
            if (leaf is Leaf.Lasting && leaf.untilIncapacitated) tellAt("resolution.effects.$index.untilIncapacitated", "untilIncapacitated")
        }
    }
    if (resolved != null && effect == null) notPlayed("resolution")
    if (turn != null && reaches != null && effect != null && allPlayed) {
        UsedFeature.OnTurn(Feature.Activation(turn, spends, effect, label, reaches, cost.any { it.magic }, insteadOf))
    } else {
        null
    }
}

// Whether an activation is decided once a turn, before its user's action, at no cost and on its user alone, as Reckless
// Attack; its keys saying so are read only then.
private fun Keys.decidedBeforeTheAction(cost: List<CostPart>?, reaches: Feature.Activation.Reach?): Boolean {
    val decided = DECIDED.all { written(it) == Yaml.TrueOrFalse(true) } && cost == emptyList<CostPart>() &&
        reaches == Feature.Activation.Reach.Itself
    if (decided) DECIDED.forEach { required(it, ANYTHING) }
    return decided
}

private val DECIDED = arrayOf("oncePerTurn", "beforeAction")

/**
 * A way of using a feature the rules play: on a turn, swapping Initiative right after it is rolled, or making a foe
 * whose attack roll hit roll again, spending a use of [RollsAgain.spends], only a foe seen where [RollsAgain.seen].
 */
internal sealed interface UsedFeature {
    class OnTurn(val activation: Feature.Activation) : UsedFeature

    data object SwapsInitiative : UsedFeature

    data class RollsAgain(val spends: Pool, val seen: Boolean) : UsedFeature

    /** Striking back at the creature whose damage it just took, as [strikes] says. */
    data class StrikesBack(val strikes: Passive.StrikeBack) : UsedFeature

    /** Using it on its own hit, before the damage is rolled, as [rider] says. */
    data class Rides(val rider: Passive.HitRider) : UsedFeature

    /** Halving an attack's damage against it with its Reaction, once the damage is rolled. */
    data object HalvesAHit : UsedFeature

    /** Cutting an attack's damage against it with its Reaction, once the damage is rolled, as [cut] says. */
    class CutsAHit(val cut: Passive.CutsAHit) : UsedFeature

    /** The Unarmed Strike any creature makes with its action, as Martial Arts' first strike, which it improves. */
    data object ActionStrike : UsedFeature

    /**
     * Spending a use of [spends] for Advantage before its user rolls one of [tests], or for Disadvantage on a foe's
     * attack roll against it, as Lucky's Luck Points.
     */
    data class Lucky(val spends: Pool, val tests: Set<Passive.Lucky.Test>) : UsedFeature
}

// Before the one using it rolls one of the rolls the trigger names, at the cost of a use of one pool and nothing else,
// on itself, with no effect written: Advantage on that roll, a save, a check or an attack roll. Before a creature's
// attack roll against it (`attacked`), the same: Disadvantage on that roll. Any other cost, reach or effect is told.
private fun Keys.lucky(rolls: Set<String>): UsedFeature? {
    required("trigger", ANYTHING)
    val cost = required("cost", Values.list(COST_PART))
    val reaches = required("targeting", REACH)
    val resolved = required("resolution", RESOLUTION)
    notPlayed(*KnownKeys.activation.without("trigger"), "unmoved", "label")
    val pool = cost?.singleOrNull()?.pool
    if (cost != null && pool == null) notPlayed("cost")
    if (reaches != null && reaches != Feature.Activation.Reach.Itself) notPlayed("targeting")
    if (resolved != null && !(resolved is Resolved.Effects && resolved.leaves.isEmpty())) notPlayed("resolution")
    val tests = rolls.mapNotNull(LUCKY_TESTS::get).toSet()
    val lucky = pool?.let { UsedFeature.Lucky(it, tests) }?.takeIf { allPlayed && tests.isNotEmpty() }
    return lucky
}

private const val ATTACKED = "attacked"

private val LUCKY_TESTS = mapOf(
    "save" to Passive.Lucky.Test.Save, "check" to Passive.Lucky.Test.Check, "attack" to Passive.Lucky.Test.Attack,
    ATTACKED to Passive.Lucky.Test.Attacked,
)

// A trigger before a creature's attack roll against the one using it, and nothing else.
private fun Yaml?.isAttacked(): Boolean {
    val trigger = this as? Yaml.Mapping ?: return false
    return trigger.entries.map { it.first } == listOf(ATTACKED) && trigger[ATTACKED] == Yaml.TrueOrFalse(true)
}

// A cost of one use of one pool and nothing else, as a Luck Point's; a Reaction's, as a Shadowy Dodge's, is not.
private fun Yaml?.isOnePool(): Boolean {
    val part = (this as? Yaml.Sequence)?.items?.singleOrNull() as? Yaml.Mapping ?: return false
    return part.entries.map { it.first } == listOf("resource")
}

// The rolls a trigger names when it is the one using it about to roll them (`before`), and nothing else: attacks,
// saves and checks. Null for any other trigger.
private fun Yaml?.ownRollsBefore(): Set<String>? {
    val trigger = this as? Yaml.Mapping ?: return null
    if (trigger.entries.map { it.first }.toSet() != setOf("rolled", "before") || trigger["before"] != Yaml.TrueOrFalse(true)) return null
    val rolled = trigger["rolled"] as? Yaml.Mapping ?: return null
    if (rolled.entries.map { it.first }.toSet() != setOf("rolls", "by") || rolled["by"] != Yaml.Text("self")) return null
    val rolls = (rolled["rolls"] as? Yaml.Sequence)?.items?.map { (it as? Yaml.Text)?.text } ?: return null
    return rolls.filterNotNull().toSet().takeIf { it.isNotEmpty() && rolls.size == it.size && it.all { roll -> roll in OWN_ROLLS } }
}

private val OWN_ROLLS = setOf("attack", "save", "check")

// When a foe's attack roll hits the one using it, a creature it sees where `seen` asks: with its Reaction and a use
// of one pool, the foe rolls again, the new roll standing. Any other cost or effect then is told; whom it targets is
// read and the foe that rolled is the one it works on.
private fun Keys.rollingAgain(): UsedFeature? {
    val seen = required("trigger", FOES_HIT)
    val cost = required("cost", Values.list(REACTION_COST))
    required("targeting", REACH)
    val resolved = required("resolution", RESOLUTION)
    notPlayed(*KnownKeys.activation.without("trigger"), "unmoved", "label")
    val pool = cost?.mapNotNull { it.pool }?.singleOrNull()
    if (cost != null && (cost.size != 2 || pool == null)) notPlayed("cost")
    val rerolls = resolved is Resolved.Effects && resolved.leaves == listOf(Leaf.Reroll)
    if (resolved != null && !rerolls) notPlayed("resolution")
    return if (seen != null && pool != null && rerolls && allPlayed) UsedFeature.RollsAgain(pool, seen) else null
}

// Whether a trigger is a foe's attack roll hitting the one using it, and nothing else but whether it must be seen.
private fun Yaml?.isAFoesHit(): Boolean {
    val trigger = this as? Yaml.Mapping ?: return false
    if (trigger.entries.any { (key, _) -> key != "rolled" && key != "seen" }) return false
    val rolled = trigger["rolled"] as? Yaml.Mapping ?: return false
    val rolls = (rolled["rolls"] as? Yaml.Sequence)?.items
    return rolled.entries.map { it.first }.toSet() == setOf("rolls", "by", "when") && rolls == listOf(Yaml.Text("attack")) &&
        rolled["by"] == Yaml.Text("foe") && rolled["when"] == Yaml.Text("hit")
}

// A foe's hit, and whether the one using it must see the foe.
private val FOES_HIT: Reads<Boolean> = Keys.map {
    required("rolled", ANYTHING)
    optional("seen", Values.trueOrFalse) ?: true
}

// One part of what making a foe roll again costs: the Reaction, or a use of a pool.
private class ReactionCost(val pool: Pool?)

private val REACTION_COST: Reads<ReactionCost> = { value, at, found ->
    when (value) {
        is Yaml.Mapping -> Keys.map {
            val pool = required("resource", POOL)
            notPlayed("count")
            pool?.let(::ReactionCost)?.takeIf { allPlayed }
        }(value, at, found)
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            Values.oneOf(mapOf("reaction" to ReactionCost(null)), setOf("action", "bonusAction", "magic", "slot"))(value, at, found)
    }
}

// When the one using it takes damage from a foe, within the trigger's `within` and the targeting's range: with its
// Reaction and a use of one pool or none, at that foe alone (one seen where the targeting asks), dice of one damage type
// dealt to it, or one melee attack made at it (`strike`). Any other cost, reach or resolution is told.
private fun Keys.strikingBack(): UsedFeature? {
    val within = required("trigger", DAMAGED)
    val cost = required("cost", Values.list(REACTION_COST))
    val reaches = required("targeting", REACH)
    val resolution = written("resolution")
    val does = when {
        resolution.strikes() -> Passive.StrikeBack.Does.Attack.also { required("resolution", ANYTHING) }
        resolution.dealsDiceAlone() -> required("resolution", DEALS)
        else -> {
            required("resolution", RESOLUTION)
            tellAt("resolution", "resolution")
        }
    }
    notPlayed(*KnownKeys.activation.without("trigger"), "unmoved", "label")
    val pools = cost?.mapNotNull { it.pool }.orEmpty()
    if (cost != null && (cost.count { it.pool == null } != 1 || pools.size > 1)) notPlayed("cost")
    val foe = reaches as? Feature.Activation.Reach.Foe
    if (reaches != null && foe == null) notPlayed("targeting")
    val feet = foe?.let { minOf(it.feet, within?.feet ?: it.feet) }
    val strikes = if (feet != null && does != null) Passive.StrikeBack(pools.singleOrNull(), feet, foe.seen, does) else null
    return strikes?.takeIf { cost != null && allPlayed }?.let(UsedFeature::StrikesBack)
}

// Whether a trigger is taking damage, and nothing else but how near its dealer must be.
private fun Yaml?.isDamaged(): Boolean {
    val trigger = this as? Yaml.Mapping ?: return false
    return trigger.entries.all { (key, _) -> key == "damaged" || key == "within" } && trigger["damaged"] == Yaml.TrueOrFalse(true)
}

// How near the creature dealing the damage must be, if the trigger says.
private class Within(val feet: Int?)

private val DAMAGED: Reads<Within> = Keys.map {
    required("damaged", ANYTHING)
    Within(optional("within", Values.whole(least = 1)))
}

// Whether a resolution makes one melee attack and does nothing else, as Retaliation's.
private fun Yaml?.strikes(): Boolean {
    val resolution = this as? Yaml.Mapping ?: return false
    val effect = ((resolution["effects"] as? Yaml.Sequence)?.items?.singleOrNull() as? Yaml.Mapping)?.entries
    return resolution.entries.map { it.first } == listOf("kind", "effects") && resolution["kind"] == Yaml.Text("automatic") &&
        effect == listOf("kind" to Yaml.Text("strike"))
}

// Whether a resolution deals one damage and does nothing else, as Storm's Thunder's.
private fun Yaml?.dealsDiceAlone(): Boolean {
    val resolution = this as? Yaml.Mapping ?: return false
    val effects = resolution["effects"]
    return resolution.entries.all { (key, _) -> key in setOf("kind", "damage", "effects") } && resolution["kind"] == Yaml.Text("automatic") &&
        (resolution["damage"] as? Yaml.Sequence)?.items?.size == 1 && (effects == null || (effects as? Yaml.Sequence)?.items?.isEmpty() == true)
}

private val DEALS: Reads<Passive.StrikeBack.Does> = Keys.map {
    required("kind", ANYTHING)
    optional("effects", ANYTHING)
    required("damage", Values.list(DICE_DAMAGE))?.singleOrNull()?.let { Passive.StrikeBack.Does.Damage(it.dice, it.type) }
}

// An Unarmed Strike with Dexterity, played only with the gate Martial Arts prints, no armour or Shield and only Monk
// weapons (`armor: none`, `wielding: monkWeapon`), so it never plays without it; told by its resolution otherwise. With
// the Bonus Action alone it is Martial Arts' Bonus Unarmed Strike; with the action alone, the Unarmed Strike any
// creature makes with it. Any other cost, a label or standing still is told.
private fun Keys.striking(
    cost: List<CostPart>?,
    reaches: Feature.Activation.Reach?,
    gated: Boolean,
    unmoved: Boolean,
    label: String?,
): UsedFeature? {
    if (!gated) return tellAt("resolution", "attack")
    if (unmoved) tellAt("unmoved", "unmoved")
    if (label != null) tellAt("label", "label")
    if (reaches != null && reaches !is Feature.Activation.Reach.Foe) notPlayed("targeting")
    val turn = cost?.singleOrNull()?.takeIf { it.pool == null && !it.magic }?.turn
    if (cost != null && turn == null) notPlayed("cost")
    val used = when (turn) {
        Feature.Activation.Cost.BonusAction -> reaches?.let {
            UsedFeature.OnTurn(Feature.Activation(turn, null, Feature.Activation.Effect.UnarmedStrike, null, it))
        }
        Feature.Activation.Cost.Action -> UsedFeature.ActionStrike
        Feature.Activation.Cost.Free, null -> null
    }
    return used.takeIf { allPlayed }
}

// Right after Initiative is rolled, at no cost, on the one using it, nothing but swapping Initiative is played; any
// other activation then is told by its trigger.
private fun Keys.swapping(cost: List<CostPart>?, reaches: Feature.Activation.Reach?, resolved: Resolved?): UsedFeature? {
    val swaps = resolved is Resolved.Effects && resolved.leaves == listOf(Leaf.SwapInitiative)
    if (cost != emptyList<CostPart>() || reaches != Feature.Activation.Reach.Itself || !swaps) tellAt("trigger", "trigger")
    return UsedFeature.SwapsInitiative.takeIf { allPlayed }
}

// Whether a trigger is right after Initiative is rolled and nothing else.
private fun Yaml?.isAtInitiative(): Boolean = when (this) {
    is Yaml.Mapping -> entries == listOf("initiative" to Yaml.TrueOrFalse(true))
    null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
}

// Any value at all, read as written.
internal val ANYTHING: Reads<Unit> = { _, _, _ -> Unit }

// One part of what an activation costs: a part of the turn, the Magic action among actions, or a use of a pool.
internal class CostPart(val turn: Feature.Activation.Cost?, val pool: Pool?, val magic: Boolean = false, val count: Int = 1)

private val TURN_PARTS = mapOf(
    "action" to CostPart(Feature.Activation.Cost.Action, null),
    "magic" to CostPart(Feature.Activation.Cost.Action, null, magic = true),
    "bonusAction" to CostPart(Feature.Activation.Cost.BonusAction, null),
)

internal val COST_PART: Reads<CostPart> = costPart(counted = false)

// One part of what a feature's way of being used on a turn costs, as [COST_PART] reads it, with a pool's `count` read.
private val FEATURE_COST_PART: Reads<CostPart> = costPart(counted = true)

// One part of a cost; a pool's `count`, of uses spent at once, read only where [counted] and told otherwise.
private fun costPart(counted: Boolean): Reads<CostPart> = { value, at, found ->
    when (value) {
        is Yaml.Mapping -> Keys.map {
            if (has("gold")) {
                notPlayed("gold")
                null
            } else {
                val pool = required("resource", POOL)
                val count = if (counted) optional("count", Values.whole(least = 1)) ?: 1 else 1.also { notPlayed("count") }
                pool?.let { CostPart(null, it, count = count) }?.takeIf { allPlayed }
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

// What the resolution's effects make together, if they make one the rules know; what spends a use of [pool].
private fun effectOf(resolved: Resolved, unmoved: Boolean, pool: Pool?, decided: Boolean): Feature.Activation.Effect? = when (resolved) {
    is Resolved.Save -> resolved.effect.takeUnless { unmoved }
    // An Unarmed Strike is read on its own ([striking]).
    Resolved.Strike -> null
    is Resolved.Effects -> {
        val leaves = resolved.leaves
        val single = leaves.singleOrNull()
        when {
            unmoved -> Feature.Activation.Effect.SteadyAim.takeIf { leaves == listOf(Leaf.NextAttackAdvantage, Leaf.NoMoving) }
            single is Leaf.Heal -> single.effect
            single is Leaf.TempHp -> Feature.Activation.Effect.TempHp(single.amount)
            single == Leaf.ExtraAction -> Feature.Activation.Effect.ExtraAction
            single is Leaf.Regain -> Feature.Activation.Effect.Regain(single.regained)
            leaves.isNotEmpty() && leaves.all { it is Leaf.EndCondition } ->
                Feature.Activation.Effect.EndConditions(leaves.filterIsInstance<Leaf.EndCondition>().map { it.condition }.toSet())
            leaves.isNotEmpty() && leaves.all { it is Leaf.Takes } ->
                Feature.Activation.Effect.Tactics(leaves.filterIsInstance<Leaf.Takes>().map { it.tactic }.toSet())
            leaves.isNotEmpty() && leaves.all { it is Leaf.UntilNextTurn } -> {
                val changes = leaves.filterIsInstance<Leaf.UntilNextTurn>().map { it.change }
                if (decided) Feature.Activation.Effect.Lasting(changes, minutes = null, endsConcentration = false, extended = false) else null
            }
            else -> lastingOf(leaves, extended = pool == RAGE)
        }
    }
}

// Changes that last the same minutes, each in its order, then, if written last, the end of the user's Concentration;
// [extended] turn by turn when they are a Rage.
private fun lastingOf(leaves: List<Leaf>, extended: Boolean): Feature.Activation.Effect.Lasting? {
    val ends = leaves.lastOrNull() == Leaf.EndConcentration
    val lasting = (if (ends) leaves.dropLast(1) else leaves).map { leaf ->
        when (leaf) {
            is Leaf.Lasting -> leaf
            is Leaf.Heal, is Leaf.TempHp, Leaf.ExtraAction, Leaf.NextAttackAdvantage, Leaf.NoMoving, Leaf.SwapInitiative, is Leaf.UntilNextTurn,
            Leaf.EndConcentration, Leaf.Reroll, is Leaf.EndCondition, is Leaf.Takes, is Leaf.Regain,
            -> return null
        }
    }
    val minutes = lasting.map { it.minutes }.distinct().singleOrNull() ?: return null
    return Feature.Activation.Effect.Lasting(lasting.map { it.change }, minutes, ends, extended)
}

// The pool of a barbarian's rages: what spends one is a Rage, whose duration the rules give in words alone (it lasts
// until the end of the user's next turn unless extended), so it is known by what it spends.
private val RAGE = Pool.of("rage")

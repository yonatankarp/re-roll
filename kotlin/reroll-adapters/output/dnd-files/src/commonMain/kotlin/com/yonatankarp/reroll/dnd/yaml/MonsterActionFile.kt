package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

// The nearest an attack reaches, in feet.
private const val NEAREST = 5

/**
 * One action a stat block prints, at its place: the action the rules play of it, or null where it is left out, and
 * whether it is an attack that costs the action, which a Multiattack may make, played or not.
 */
internal class PrintedAction(val played: Monster.Action?, val attackWithTheAction: Boolean)

/**
 * A stat block's action, as the rules play it: an attack that costs the action, at one foe within a number of feet and
 * with Disadvantage past its normal range where it prints one, with its printed bonus to hit and its damage, and nothing
 * on a hit or a miss. A rider on a hit or a miss, which only adds to what the attack does, is told and left off, and the
 * attack plays without it, as it does without keeping those riders on one creature at a time. Any other action, and one
 * with any other piece the rules do not play, is left out, and each piece told. Its name may be anything but empty.
 */
internal val PRINTED_ACTION: Reads<PrintedAction> = Keys.map {
    val toldBefore = told
    val name = required("name", ACTION_NAME)
    notPlayed("recharge", "perDay", "shapes", "rolled")
    val attack = required("activation", ATTACK_ACTIVATION)
    val withTheAction = attacksWithTheAction(written("activation"))
    val plays = attack?.takeIf { told - toldBefore == it.ridersLeftOff }
    name?.let { PrintedAction(plays?.let { Monster.Action(name, it.attack) }, withTheAction) }
}

// An attack as read, with how many riders it plays without, each told.
private class ReadAttack(val attack: Attack, val ridersLeftOff: Int)

private val ACTION_NAME: Reads<String> = { value, at, found ->
    Values.text(value, at, found)?.let { if (it.isEmpty()) null.also { found.flaws += Flaw(at, Problem.TooShort(1)) } else it }
}

private val ATTACK_ACTIVATION: Reads<ReadAttack> = Keys.map {
    val cost = required("cost", Values.list(COST_PART))
    val reach = required("targeting", REACH)
    val attack = required("resolution", ATTACK)
    // Keeping its effects on one creature at a time only bears on its riders, so it is left off with them.
    val toldBefore = told
    notPlayed("oneTarget")
    val oneTarget = told - toldBefore
    notPlayed(*KnownKeys.activation.without("oneTarget"))
    // Every attack a stat block prints that the rules play costs the action and nothing else.
    val action = cost?.singleOrNull()?.takeIf { it.turn == Feature.Activation.Cost.Action }
    // A cost of parts each read, other than the action alone, is told as a whole; a part told already says enough.
    if (cost != null && action == null && cost.size == partsOf(written("cost"))) tellAt("cost", "cost")
    val feet = when (reach) {
        is Feature.Activation.Reach.Foe -> reach.feet
        null -> null
        Feature.Activation.Reach.Itself, is Feature.Activation.Reach.Ally, is Feature.Activation.Reach.BloodiedAllies ->
            tellAt("targeting", "targeting")
    }
    if (feet != null && feet < NEAREST) refuse("targeting", Problem.TooSmall(NEAREST))
    // A normal range reaches short of the farthest the attack reaches.
    val normal = attack?.normal
    val fits = feet != null && (normal == null || normal < feet)
    if (feet != null && feet >= NEAREST && !fits) refuse("resolution.attack.normalRange", Problem.TooBig(feet - 1))
    if (action != null && feet != null && feet >= NEAREST && fits && attack != null) {
        val ridersLeftOff = attack.ridersLeftOff
        ReadAttack(attack.at(Attack.Range(feet, normal)), ridersLeftOff + if (ridersLeftOff > 0) oneTarget else 0)
    } else {
        null
    }
}

// An attack roll as a stat block prints it, waiting for how far it reaches, with how many riders it plays without.
private class UnrangedAttack(private val bonus: Int, private val damage: List<Damage>, val normal: Int?, val ridersLeftOff: Int) {
    fun at(range: Attack.Range): Attack = Attack(bonus, damage, range)
}

// Riders on a hit or a miss that only add to what the attack does, to the one it targets or for the attacker: each is
// told and left off, and the attack plays without it, weaker than printed and never stronger.
private val RIDERS = arrayOf(
    "onHit", "onMiss", "onHitSave", "onHitOncePerTurn", "drain", "missDamage", "burst", "natural20",
    "breaksConcentration", "vs", "leap",
)

private val ATTACK: Reads<UnrangedAttack> = kinded(
    mapOf(
        "attack" to {
            val roll = required("attack", ATTACK_ROLL)
            val damage = required("damage", Values.list(DEALT, atLeastOne = true))
            // An Oathbow's sworn enemy also puts Disadvantage on the bearer's other attacks, so it is never left off.
            notPlayed("sworn")
            val plays = roll != null && damage != null && allPlayed
            val toldBefore = told
            notPlayed(*RIDERS)
            if (plays && roll != null && damage != null) UnrangedAttack(roll.bonus, damage, roll.normal, told - toldBefore) else null
        },
    ),
    KnownKinds.resolutions,
)

// The printed bonus of a weapon attack, and the normal range past which it has Disadvantage where one is printed; one
// worked out from an ability, and a spell attack, are not played yet.
private class AttackRoll(val bonus: Int, val normal: Int?)

private val ATTACK_ROLL: Reads<AttackRoll> = Keys.map {
    required("type", Values.oneOf(mapOf("weapon" to Unit), setOf("spell")))
    notPlayed("ability")
    val bonus = optional("flatBonus", Values.whole())
    val normal = optional("normalRange", Values.whole(least = NEAREST))
    notPlayed("proficient", "itemBonus", "bypassCover", "unarmed", "finesse", "shadowAdvantage")
    if (!has("flatBonus") && !has("ability")) tellWhole("ability")
    bonus?.takeIf { allPlayed }?.let { AttackRoll(it, normal) }
}

// Whether an action as written is an attack that costs the action alone, read from its activation as it stands.
private fun attacksWithTheAction(activation: Yaml?): Boolean = when (activation) {
    is Yaml.Mapping -> {
        val cost = when (val parts = activation["cost"]) {
            is Yaml.Sequence -> parts.items.singleOrNull()
            null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
        }
        val kind = when (val resolution = activation["resolution"]) {
            is Yaml.Mapping -> resolution["kind"]
            null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
        }
        cost.says("action") && kind.says("attack")
    }
    null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
}

private fun Yaml?.says(word: String): Boolean = when (this) {
    is Yaml.Text -> text == word
    null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
}

// How many parts are written in a list, or none where it is no list.
private fun partsOf(written: Yaml?): Int = when (written) {
    is Yaml.Sequence -> written.items.size
    null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> 0
}

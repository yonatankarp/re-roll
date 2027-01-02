package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A Parry's activation as read: the [bonus] it adds to Armor Class, whether only against a [melee] attack, whether the
 * bonus [lasts] until the start of the monster's next turn, and the [pool] a use of it spends, if any.
 */
internal class ParryActivation(val bonus: Int, val melee: Boolean, val lasts: Boolean, val pool: Pool?)

/**
 * The activation of a stat block's Reaction that raises its Armor Class against a hit, as a Parry: it costs the Reaction
 * and at most one use of a pool, it is set off by an attack roll hitting the monster (`trigger: { hitByAttack: true }`),
 * only a melee one where it writes `melee: true`, it targets the monster itself, and it adds the `bonus` of its one
 * effect (`kind: acAgainstHit`) to its Armor Class against that attack, dealing no damage; or, as a mage's Shield, its
 * one effect is a bonus to Armor Class until the start of its next turn (`kind: modifier`, `modifier: { kind: bonus, to:
 * ac }`, `duration: { until: yourNextTurnStart }`), which counts against the attack that set it off too, and beside
 * which a note is read as nothing and the Magic Missile it answers too (`targetedBySpell`). Every other piece of its
 * trigger, another effect beside it (as a Riposte's attack back or a teleport), and every other key an activation may
 * write is told, and nothing plays.
 */
internal val PARRY_ACTIVATION: Reads<ParryActivation> = Keys.map {
    val pools = required("cost", Values.list(REACTION_OR_A_USE))?.mapNotNull { it.pool }
    if (pools != null && pools.size > 1) tellAt("cost", "cost")
    val trigger = required("trigger", HIT_TRIGGER)
    required("targeting", ITS_OWN)
    val raise = required("resolution", RAISED_AGAINST_THE_HIT)
    notPlayed(*KnownKeys.activation.without("trigger"))
    // shortcut: a Shield's answer to Magic Missile (`targetedBySpell`) is read and never taken, weaker than printed;
    // upgrade when a stat block's Reaction answers a spell that targets it.
    if (trigger?.answersASpell == true && raise?.lasts != true) tellAt("trigger.targetedBySpell", "targetedBySpell")
    if (raise != null && trigger != null && allPlayed) ParryActivation(raise.bonus, trigger.melee, raise.lasts, pools?.singleOrNull()) else null
}

/**
 * Whether an action as written is a Reaction that raises its monster's Armor Class against a hit: it costs the Reaction,
 * with nothing else but uses of pools, and one of its effects adds to Armor Class against the attack (`kind:
 * acAgainstHit`) or until the start of its next turn ([lastingBonus]).
 */
internal fun parries(activation: Yaml?): Boolean {
    val written = activation as? Yaml.Mapping ?: return false
    val cost = (written["cost"] as? Yaml.Sequence)?.items.orEmpty()
    val reaction = cost.filterIsInstance<Yaml.Text>().map { it.text } == listOf("reaction")
    val rest = cost.filter { it !is Yaml.Text }.all { (it as? Yaml.Mapping)?.get("resource") != null }
    val effects = ((written["resolution"] as? Yaml.Mapping)?.get("effects") as? Yaml.Sequence)?.items.orEmpty()
    val raises = effects.any { ((it as? Yaml.Mapping)?.get("kind") as? Yaml.Text)?.text == "acAgainstHit" || lastingBonus(it) != null }
    return reaction && rest && raises
}

// A trigger as read: whether only a melee hit sets it off, and whether it also answers a spell that targets the monster.
private class HitTrigger(val melee: Boolean, val answersASpell: Boolean)

// Being hit by an attack roll, whether only by a melee one, and the spell it also answers, if any; any other piece of a
// trigger is told.
private val HIT_TRIGGER: Reads<HitTrigger> = Keys.map {
    val hit = optional("hitByAttack", Values.trueOrFalse) == true
    val melee = optional("melee", Values.trueOrFalse) == true
    val spell = optional("targetedBySpell", Values.contentId)
    notPlayed(*KnownKeys.trigger.without("hitByAttack", "melee", "targetedBySpell"))
    if (!hit) tellWhole("trigger")
    HitTrigger(melee, spell != null).takeIf { hit && allPlayed }
}

// Whether a stat block's Reaction targets the monster itself, written `self: true`; any other target, as a Riposte's
// attacker, is told, and nothing of it read.
internal val ITS_OWN: Reads<Boolean> = Keys.map {
    val itself = written("self") == Yaml.TrueOrFalse(true) && !has("creatures")
    if (itself) {
        required("self", Values.trueOrFalse)
    } else {
        leaveTheRest()
        tellWhole("targeting")
    }
}

// A Parry's raise as read: its bonus, and whether it lasts until the start of the monster's next turn.
private class Raise(val bonus: Int, val lasts: Boolean)

// One effect of a Parry: its raise, or a note beside it, read as nothing.
private sealed interface ParryPart {
    class Raised(val raise: Raise) : ParryPart

    data object Noted : ParryPart
}

// What a Parry does: no damage, and the one effect raising its Armor Class, with notes beside one that lasts.
private val RAISED_AGAINST_THE_HIT: Reads<Raise> = kinded(
    mapOf(
        "automatic" to {
            val parts = required("effects", Values.list(RAISED_AC, atLeastOne = true))
            notPlayed("damage", "burst")
            val raises = parts?.filterIsInstance<ParryPart.Raised>()?.map { it.raise }
            val noted = parts.orEmpty().any { it == ParryPart.Noted }
            if (raises != null && (raises.size != 1 || (noted && !raises.single().lasts))) tellAt("effects", "effects")
            raises?.singleOrNull()?.takeIf { allPlayed }
        },
    ),
    KnownKinds.resolutions,
)

// One effect adding to Armor Class against the attack, or until the monster's next turn starts, or a note; any other
// kind is told.
private val RAISED_AC: Reads<ParryPart> = { value, at, found ->
    val lasting = lastingBonus(value)
    if (lasting != null) {
        Keys.map {
            leaveTheRest()
            ParryPart.Raised(Raise(lasting, lasts = true))
        }(value, at, found)
    } else {
        kinded(
            mapOf(
                "acAgainstHit" to { required("bonus", Values.whole(least = 1))?.let { ParryPart.Raised(Raise(it, lasts = false)) } },
                "note" to {
                    required("text", Values.text)
                    ParryPart.Noted
                },
            ),
            KnownKinds.effects,
        )(value, at, found)
    }
}

/**
 * The bonus an effect as written adds to Armor Class until the start of its giver's next turn, written as a mage's
 * Shield writes it: `{ kind: modifier, modifier: { kind: bonus, to: ac, amount: { bonus: { base: 5, add: [] } } },
 * duration: { until: yourNextTurnStart } }`, nothing else beside; null for any other effect.
 */
private fun lastingBonus(effect: Yaml?): Int? {
    val written = effect as? Yaml.Mapping ?: return null
    val modifier = written["modifier"] as? Yaml.Mapping ?: return null
    val amount = modifier["amount"] as? Yaml.Mapping ?: return null
    val bonus = amount["bonus"] as? Yaml.Mapping ?: return null
    val base = (bonus["base"] as? Yaml.Number)?.value ?: return null
    val added = (bonus["add"] as? Yaml.Sequence)?.items
    val until = ((written["duration"] as? Yaml.Mapping)?.get("until") as? Yaml.Text)?.text
    val shaped = written.entries.map { it.first }.toSet() == setOf("kind", "modifier", "duration") &&
        modifier.entries.map { it.first }.toSet() == setOf("kind", "to", "amount") && amount.entries.size == 1 &&
        bonus.entries.map { it.first }.toSet() == setOf("base", "add") && added?.isEmpty() == true &&
        (written["kind"] as? Yaml.Text)?.text == "modifier" && (modifier["kind"] as? Yaml.Text)?.text == "bonus" &&
        (modifier["to"] as? Yaml.Text)?.text == "ac" && until == "yourNextTurnStart" &&
        (written["duration"] as? Yaml.Mapping)?.entries?.size == 1
    return base.toInt().takeIf { shaped && it >= 1 && it.toDouble() == base }
}

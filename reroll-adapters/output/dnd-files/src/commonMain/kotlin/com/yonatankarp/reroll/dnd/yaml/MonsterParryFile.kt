package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A Parry's activation as read: the [bonus] it adds to Armor Class, whether only against a [melee] attack, whether the
 * bonus [lasts] until the start of the monster's next turn, the [pool] a use of it spends, if any, and the place of the
 * attack it [strikesWith] at the attacker once it misses, if any.
 */
internal class ParryActivation(val bonus: Int, val melee: Boolean, val lasts: Boolean, val pool: Pool?, val strikesWith: Int?)

/**
 * The activation of a stat block's Reaction that raises its Armor Class against a hit, as a Parry: it costs the Reaction
 * and at most one use of a pool, it is set off by an attack roll hitting the monster (`trigger: { hitByAttack: true }`),
 * only a melee one where it writes `melee: true`, it targets the monster itself, and it adds the `bonus` of its one
 * effect (`kind: acAgainstHit`) to its Armor Class against that attack, dealing no damage; or, as a mage's Shield, its
 * one effect is a bonus to Armor Class until the start of its next turn (`kind: modifier`, `modifier: { kind: bonus, to:
 * ac }`, `duration: { until: yourNextTurnStart }`), which counts against the attack that set it off too, and beside
 * which a note is read as nothing and the Magic Missile it answers too (`targetedBySpell`). Beside the raise, as a
 * pirate captain's Riposte, it may make one of its monster's [attacks], by name, at the attacker once it misses (`kind:
 * strike`, with no Advantage and no approach), targeting that one foe. Every other piece of its trigger, another effect
 * beside it (as a teleport), and every other key an activation may write is told, and nothing plays.
 */
internal fun parryActivation(attacks: Map<String, Int>): Reads<ParryActivation> = Keys.map {
    val pools = required("cost", Values.list(REACTION_OR_A_USE))?.mapNotNull { it.pool }
    if (pools != null && pools.size > 1) tellAt("cost", "cost")
    val trigger = required("trigger", HIT_TRIGGER)
    if (strikes(written("resolution"))) required("targeting", THE_ATTACKER) else required("targeting", ITS_OWN)
    val raise = required("resolution", raisedAgainstTheHit(attacks))
    notPlayed(*KnownKeys.activation.without("trigger"))
    // shortcut: a Shield's answer to Magic Missile (`targetedBySpell`) is read and never taken, weaker than printed;
    // upgrade when a stat block's Reaction answers a spell that targets it.
    if (trigger?.answersASpell == true && raise?.lasts != true) tellAt("trigger.targetedBySpell", "targetedBySpell")
    if (raise != null && trigger != null && allPlayed) {
        ParryActivation(raise.bonus, trigger.melee, raise.lasts, pools?.singleOrNull(), raise.strikesWith)
    } else {
        null
    }
}

// Whether a resolution as written makes an attack back (`kind: strike`) among its effects.
private fun strikes(resolution: Yaml?): Boolean {
    val effects = ((resolution as? Yaml.Mapping)?.get("effects") as? Yaml.Sequence)?.items.orEmpty()
    return effects.any { ((it as? Yaml.Mapping)?.get("kind") as? Yaml.Text)?.text == "strike" }
}

// The one foe an attack back is made at, the attacker, written as one enemy within a range; a targeting of more than
// one, or writing anything else, is told whole.
private val THE_ATTACKER: Reads<Unit> = { value, at, found ->
    val others = (value as? Yaml.Mapping)?.entries?.map { it.first }.orEmpty() - setOf("creatures", "side", "range")
    Keys.map {
        val count = required("creatures", Values.whole(least = 1))
        required("side", Values.oneOf(mapOf("enemy" to Unit), setOf("ally", "any")))
        // The range is the importer's, not the attack's: the attack back reaches as far as its own attack does.
        optional("range", Values.whole(least = 1))
        val told = others.isNotEmpty() || (count != null && count != 1)
        if (told) {
            leaveTheRest()
            tellWhole("targeting")
        }
        Unit.takeUnless { told }
    }(value, at, found)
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

// A Parry's raise as read: its bonus, whether it lasts until the start of the monster's next turn, and the place of the
// attack it strikes back with, if any.
private class Raise(val bonus: Int, val lasts: Boolean, val strikesWith: Int? = null)

// One effect of a Parry: its raise, a note beside it, read as nothing, or the attack it makes back, by its place.
private sealed interface ParryPart {
    class Raised(val raise: Raise) : ParryPart

    data object Noted : ParryPart

    class Struck(val place: Int) : ParryPart
}

// What a Parry does: no damage, and the one effect raising its Armor Class, with notes beside one that lasts, or with
// one attack back beside one that does not.
private fun raisedAgainstTheHit(attacks: Map<String, Int>): Reads<Raise> = kinded(
    mapOf(
        "automatic" to {
            val parts = required("effects", Values.list(raisedAc(attacks), atLeastOne = true))
            notPlayed("damage", "burst")
            val raises = parts?.filterIsInstance<ParryPart.Raised>()?.map { it.raise }
            val noted = parts.orEmpty().any { it == ParryPart.Noted }
            val struck = parts.orEmpty().filterIsInstance<ParryPart.Struck>()
            val lasts = raises?.singleOrNull()?.lasts == true
            if (raises != null && (raises.size != 1 || (noted && !lasts) || struck.size > 1 || (struck.isNotEmpty() && lasts))) {
                tellAt("effects", "effects")
            }
            raises?.singleOrNull()?.takeIf { allPlayed }?.let { Raise(it.bonus, it.lasts, struck.singleOrNull()?.place) }
        },
    ),
    KnownKinds.resolutions,
)

// One effect adding to Armor Class against the attack, or until the monster's next turn starts, a note, or an attack
// back with one of [attacks] by name, with no Advantage, no approach and no teleport beside it; any other kind is told.
private fun raisedAc(attacks: Map<String, Int>): Reads<ParryPart> = { value, at, found ->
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
                "strike" to {
                    val named = required("action", Values.text)
                    if (optional("advantage", Values.trueOrFalse) == true) tellAt("advantage", "advantage")
                    if (optional("approach", Values.trueOrFalse) == true) tellAt("approach", "approach")
                    notPlayed("near")
                    val place = named?.let { attacks[it] ?: tellAt("action", "action") }
                    place?.takeIf { allPlayed }?.let(ParryPart::Struck)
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

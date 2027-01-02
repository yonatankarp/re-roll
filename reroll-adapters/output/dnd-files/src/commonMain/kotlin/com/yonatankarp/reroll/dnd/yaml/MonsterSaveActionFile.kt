package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.Monster.Save.Rider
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
 * besides, where it is of limited use), at up to a count of foes within a number of feet ([SAVE_REACH]) or on every
 * creature in an area as [SAVE_AREA] reads it, a save of one ability against the DC printed
 * (`dc.base`, with nothing added), damage on a failure, rolled once, and on a success half of it (`onSuccessDamage:
 * half`) or none, going worse for the types of creature its `edges` name ([SAVE_EDGE]), and the conditions a failure
 * gives besides (`onFail`, each `applyCondition` as [AFFLICTED] reads it) and what else it leaves ([FAILURES]), and the
 * immunity a success leaves (`onSuccess`, an `areaImmunity` as [IMMUNITY] reads it). Whatever else a
 * failure or a success does (`onFail`, `onSuccess`) is told effect by effect, by its kind (a
 * modifier's by its modifier's kind), and leaves the action out, as does every other piece the rules do not play
 * (any other targeting, `advantage`, a damage type picked on each use, a cost but the action or the Bonus Action), each
 * told: a save is never played with a piece missing, which could play stronger than printed.
 */
internal val SAVE_ACTIVATION: Reads<ReadSave> = Keys.map {
    val cost = required("cost", Values.list(COST_PART))
    // An area is read as a save action's own ([SAVE_AREA]); any other targeting as one foe's ([SAVE_REACH]).
    val filled = (written("targeting") as? Yaml.Mapping)?.get("area") != null
    val area = if (filled) required("targeting", SAVE_AREA) else null
    val reach = if (filled) null else required("targeting", SAVE_REACH)
    val save = required("resolution", MONSTER_SAVE)
    notPlayed(*KnownKeys.activation)
    val pools = cost?.mapNotNull { it.pool }.orEmpty()
    val turns = cost?.mapNotNull { it.turn }.orEmpty()
    val whole = cost?.takeIf { turns.size == 1 && pools.size <= 1 && turns.size + pools.size == it.size }
    val bonusAction = turns.singleOrNull() == Feature.Activation.Cost.BonusAction
    // shortcut: a Bonus Action's save deals no damage and gives only conditions that end with a turn, upgrade when the
    // stone a gaze leaves, a nimbus' fright and a vampire's charm are written to last as the SRD prints them.
    val brief = save == null || (save.damage.isEmpty() && save.afflicts.all { it.endsWithATurn })
    val part = whole?.takeIf { turns.single() == Feature.Activation.Cost.Action || (bonusAction && brief) }
    // A cost of parts each read, other than the ones that play, is told as a whole; a part told already says enough.
    if (cost != null && part == null && cost.size == partsOf(written("cost"))) tellAt("cost", "cost")
    val feet = when (val first = reach?.reach) {
        is Feature.Activation.Reach.Foe -> first.feet
        null -> area?.feet
        Feature.Activation.Reach.Itself, is Feature.Activation.Reach.Ally, is Feature.Activation.Reach.BloodiedAllies ->
            tellAt("targeting", "targeting")
    }
    // An area plays on every creature it catches, so it reaches no count of foes.
    // Only a foe the user sees where the targeting says `seen`; an area is aimed only at one it sees, whatever it says.
    val seen = (reach?.reach as? Feature.Activation.Reach.Foe)?.seen == true
    if (part != null && feet != null && save != null) {
        ReadSave(feet, save, pools.singleOrNull(), reach?.count ?: 1, reach?.within, area?.area, seen, bonusAction)
    } else {
        null
    }
}

// Whether the condition ends by itself as a turn starts or ends, with no worse one after it.
private val Monster.Afflict.endsWithATurn: Boolean
    get() = worse == null && !endsOnDamage && when (lasts) {
        Monster.Lasting.UntilItsNextTurnStarts, Monster.Lasting.UntilItsNextTurnEnds, Monster.Lasting.UntilTheTargetsNextTurnEnds,
        Monster.Lasting.UntilTheTurnEnds,
        -> true
        is Monster.Lasting.Minutes -> false
    }

/**
 * A save action as read: how far it reaches, the save it forces, the pool a use of it spends, if any, how many foes it
 * reaches, how near to the first the others are kept, if it says, the area it fills, if any, whether it reaches only
 * foes its user sees, and whether it costs the Bonus Action in place of the action.
 */
internal class ReadSave(
    val feet: Int,
    val save: Monster.Save,
    val pool: Pool?,
    val count: Int,
    val within: Int?,
    val area: Monster.SaveAction.Area?,
    val seen: Boolean,
    val bonusAction: Boolean = false,
)

/** Whether an activation as written resolves by a saving throw (`resolution.kind: save`). */
internal fun resolvesBySave(activation: Yaml?): Boolean {
    val kind = ((activation as? Yaml.Mapping)?.get("resolution") as? Yaml.Mapping)?.get("kind")
    return (kind as? Yaml.Text)?.text == "save"
}

internal val MONSTER_SAVE: Reads<Monster.Save> = kinded(
    mapOf(
        "save" to {
            val ability = required("ability", Values.oneOf(Words.abilities))
            val dc = required("dc", PRINTED_DC)
            val damage = optional("damage", Values.list(PICKED_DEALT)).orEmpty()
            if (damage.any { it.types.isNotEmpty() }) tellAt("damage", "types")
            val halved = optional("onSuccessDamage", Values.oneOf(mapOf("half" to true, "none" to false), setOf("full"))) ?: false
            val failures = optional("onFail", FAILURES).orEmpty()
            val afflicts = failures.mapNotNull { it.afflict }
            val riders = failures.mapNotNull { it.rider }
            val edges = optional("edges", Values.list(SAVE_EDGE).toldIfMisread()).orEmpty()
            val immunities = optional("onSuccess", IMMUNITIES).orEmpty()
            if (immunities.size > 1) tellAt("onSuccess", "onSuccess")
            notPlayed("hpAtMost", "slayAtMost", "chosen", "damageWithin", "burst", "fissure")
            notPlayedWhenTrue("advantage", "willing", "heard")
            // A save that deals no damage, gives no condition and does nothing else told is told by its damage, so it is
            // never left out unsaid.
            if (damage.isEmpty() && afflicts.isEmpty() && riders.none { it is Rider.Hampers } && allPlayed) tellAt("damage", "damage")
            if (afflicts.map { it.condition }.distinct().size != afflicts.size || !tiedWithin(afflicts) || !worsenedAlone(afflicts)) {
                tellAt("onFail", "onFail")
            }
            if (!leftWith(riders, afflicts)) tellAt("onFail", "onFail")
            if (ability != null && dc != null && allPlayed) Monster.Save(ability, dc, damage, halved, afflicts, immunities.singleOrNull(), riders, edges) else null
        },
    ),
    KnownKinds.resolutions,
)

// Whether each condition tied to another ends with one the same save gives, not itself, and given on every failure
// the tied one is given on, to a creature of any size, so it is never given without the condition it ends with.
private fun tiedWithin(afflicts: List<Monster.Afflict>): Boolean = afflicts.all { tied ->
    val root = tied.endsWith?.let { root -> afflicts.find { it.condition == root } }
    tied.endsWith == null || (root != null && root !== tied && root.largest == null && (root.failedBy ?: 0) <= (tied.failedBy ?: 0))
}

// Whether a condition a second failure worsens is all the save gives, as that failure ends whatever the save left.
private fun worsenedAlone(afflicts: List<Monster.Afflict>): Boolean = afflicts.size <= 1 || afflicts.none { it.worse != null }

// Whether what a failure leaves besides its conditions is all it leaves: a maximum lowered would come back as a
// condition beside it ends, and later damage never dealt, its turn passed over, ends with all that its source left. What
// hampers a creature may end with a condition of the same save ([holds]).
private fun leftWith(riders: List<Rider>, afflicts: List<Monster.Afflict>): Boolean = riders.size <= 1 && riders.all { rider ->
    when (rider) {
        is Rider.DamageAtItsTurnEnd, Rider.LowersItsMaxHp -> afflicts.isEmpty()
        is Rider.Hampers -> rider.endsWith?.let { root -> afflicts.any { it.holds(root) } } ?: afflicts.isEmpty()
    }
}

// Whether [this] is the condition [root], given on every failure to a creature of any size, tied to no other and with no
// worse one after it, so what ends with it is never given without it.
private fun Monster.Afflict.holds(root: Condition): Boolean =
    condition == root && failedBy == null && largest == null && endsWith == null && worse == null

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

// What a success does: the immunity it leaves read as [IMMUNITY] reads it, and every other effect told at its place by
// its kind, a modifier by its modifier's kind.
private val IMMUNITIES: Reads<List<Monster.Immunity>> = effects(mapOf("areaImmunity" to { effect, at, found -> IMMUNITY(effect, at, found) }))

/**
 * The immunity a stat block's successful save leaves, as the rules play it: against the same action, from the creature
 * that forced it or, with `kin: true`, from every creature of its stat block, for whole minutes (`duration.minutes`).
 * Any other time is told `duration`; any other key of the modifier is told by its key.
 */
private val IMMUNITY: Reads<Monster.Immunity> = Keys.map {
    required("kind", Values.text)
    val kin = optional(
        "modifier",
        Keys.map {
            required("kind", Values.text)
            optional("kin", Values.trueOrFalse) == true
        },
    )
    // An immunity written as its own kind, with no modifier, is told, never dropped: the save would play without it.
    if (kin == null) tellAt("kind", "areaImmunity")
    val lasts = optional("duration", LASTS)
    val minutes = (lasts as? Lasts.Minutes)?.let { wholeMinutes(it.minutes) }
    if (minutes == null) tellAt("duration", "duration")
    if (kin != null && minutes != null && allPlayed) Monster.Immunity(minutes, kin) else null
}

private fun kindOf(effect: Yaml): String? {
    val written = effect as? Yaml.Mapping ?: return null
    val kind = (written["kind"] as? Yaml.Text)?.text
    val modifier = ((written["modifier"] as? Yaml.Mapping)?.get("kind") as? Yaml.Text)?.text
    return if (kind == "modifier" && modifier != null) modifier else kind
}

// One thing a failure does besides the damage: a condition it gives, or something else it leaves.
private class Left(val afflict: Monster.Afflict? = null, val rider: Rider? = null)

// What a failure does besides the damage: each condition it gives read as [AFFLICTED] reads it, a Hit Point maximum
// lowered by the damage (`drainMaxHp`), damage dealt later as [LATER_DAMAGE] reads it, what hampers its next turn as
// [HAMPERED] reads it, and every other effect told at its place by its kind, a modifier by its modifier's kind.
// shortcut: a Speed of 0 while Charmed is told, and the incubus's Hypnotic Pattern with it, upgrade when the data writes
// that only a creature that can see the pattern saves against it.
private val FAILURES: Reads<List<Left>> = effects(
    mapOf(
        "applyCondition" to { effect, at, found -> AFFLICTED(effect, at, found)?.let { Left(afflict = it) } },
        "drainMaxHp" to Keys.map { required("kind", Values.text)?.let { Left(rider = Rider.LowersItsMaxHp) }?.takeIf { allPlayed } }.toldIfMisread("drainMaxHp"),
        "lingeringDamage" to LATER_DAMAGE.toldIfMisread("lingeringDamage").let { later -> { effect, at, found -> later(effect, at, found)?.let { Left(rider = it) } } },
        "actionLimit" to HAMPERED.toldIfMisread("actionLimit").let { hampered -> { effect, at, found -> hampered(effect, at, found)?.let { Left(rider = it) } } },
    ),
)

// A list of effects, each of a kind among [read] read so and every other told at its place by its kind, a modifier by
// its modifier's kind.
private fun <T> effects(read: Map<String, Reads<T>>): Reads<List<T>> = { value, at, found ->
    when (value) {
        is Yaml.Sequence -> value.items.mapIndexedNotNull { place, effect ->
            val reads = read[kindOf(effect)]
            if (reads != null) {
                reads(effect, "$at.$place", found)
            } else {
                null.also { found.notPlayed += NotPlayedYet("$at.$place", kindOf(effect) ?: at.substringAfterLast('.')) }
            }
        }
        null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            null.also { found.flaws += Flaw(at, Problem.WrongShape(Shape.List, value?.shape ?: Shape.Absent)) }
    }
}

/**
 * A condition a stat block's failed save gives, as the rules play it: one the content names, but Grappled (a grapple
 * needs its escape DC, told), lasting until the start or the end of the giver's next turn (`until: yourNextTurnStart`,
 * `yourNextTurnEnd`), until the end of the target's next turn (`itsNextTurnEnd`), or for whole minutes, held with
 * Concentration or not; saved against again at the end of each of its turns (`repeatSave`), ended by damage
 * (`endsOnDamage`) and by another creature's action (`shake`), where written true; lasting only while the target has
 * another condition the same save gives (`endsWith: <condition>`); given only on a failure by a margin or more
 * (`failBy: N`, at least 1) and only to a target no larger than `maxSize`; and turned by a failure of the save it repeats
 * into the condition `secondFailure` writes ([WORSE_LEFT]). Any other time, and every other piece written beside it, is told by its key.
 */
private val AFFLICTED: Reads<Monster.Afflict> = Keys.map {
    required("kind", Values.text)
    val condition = required("condition", Values.oneOf(Words.conditions))
    // A grapple a save gives is told whole: it needs its escape DC and #305's hold, which a save does not give yet.
    if (condition == Condition.Grappled) return@map tellWhole("grappled").also { leaveTheRest() }
    val lasts = optional("duration", LASTS)
    val lasting = lasts?.let(::lastingOf)
    val repeats = optional("repeatSave", Values.trueOrFalse) == true
    val endsOnDamage = optional("endsOnDamage", Values.trueOrFalse) == true
    val shaken = optional("shake", Values.trueOrFalse) == true
    val endsWith = optional("endsWith", Values.oneOf(Words.conditions))
    val failedBy = optional("failBy", Values.whole())
    if (failedBy != null && failedBy < 1) refuse("failBy", Problem.TooSmall(1))
    val largest = optional("maxSize", Values.oneOf(Words.sizeOf).toldIfMisread())
    val worse = optional("secondFailure", WORSE_LEFT.toldIfMisread())
    if (worse != null && !repeats) tellWhole("secondFailure")
    // shortcut: a save again on damage, an escape and the rest are told, as the rules of a stat block's save play none of
    // them, upgrade as each plays.
    notPlayed(*UNPLAYED_PIECES)
    if (lasting == null) tellAt("duration", "duration")
    if (condition != null && lasting != null && allPlayed && (failedBy == null || failedBy >= 1)) {
        Monster.Afflict(condition, lasting, repeats, endsOnDamage, shaken, endsWith, failedBy, largest, worse)
    } else {
        null
    }
}

// How long what a stat block gives lasts, of the times the rules play; null for any other.
private fun lastingOf(lasts: Lasts): Monster.Lasting? = when (lasts) {
    is Lasts.Until -> MONSTER_MOMENTS[lasts.moment]
    is Lasts.Minutes -> wholeMinutes(lasts.minutes)?.let { Monster.Lasting.Minutes(it) }
    is Lasts.Concentration -> wholeMinutes(lasts.minutes)?.let { Monster.Lasting.Minutes(it, concentration = true) }
    Lasts.Instant, Lasts.Described -> null
}

// The worse condition a second failure leaves, kept for its own time and ended by damage where it says so; one counted
// over several failures is told, as is Grappled, which needs its escape DC.
private val WORSE_LEFT: Reads<Monster.Afflict.Worse> = Keys.map {
    val condition = required("condition", Values.oneOf(Words.conditions))
    if (condition == Condition.Grappled) tellAt("condition", "grappled")
    val lasting = optional("duration", LASTS)?.let(::lastingOf)
    val endsOnDamage = optional("endsOnDamage", Values.trueOrFalse) == true
    notPlayed("count")
    if (lasting == null) tellAt("duration", "duration")
    if (condition != null && lasting != null && allPlayed) Monster.Afflict.Worse(condition, lasting, endsOnDamage) else null
}

/**
 * The moments of a fight a condition a stat block gives may last until, as written: the start or the end of the giver's
 * next turn, the end of the target's own next turn, and the end of the turn it is given in.
 */
internal val MONSTER_MOMENTS = mapOf(
    "yourNextTurnStart" to Monster.Lasting.UntilItsNextTurnStarts,
    "yourNextTurnEnd" to Monster.Lasting.UntilItsNextTurnEnds,
    "itsNextTurnEnd" to Monster.Lasting.UntilTheTargetsNextTurnEnds,
    "turnEnd" to Monster.Lasting.UntilTheTurnEnds,
)

private val UNPLAYED_PIECES = arrayOf(
    "saveOnDamage", "escape", "escapeDc", "immuneWith", "cantStand", "endSave",
    "hpAtMost", "hpAbove", "option", "flee", "actionSave", "failExhaustion", "clings", "web", "endsOnSpell",
    "endsOn", "endsInLight", "untilIncapacitated", "casterIncapacitated", "banish",
)

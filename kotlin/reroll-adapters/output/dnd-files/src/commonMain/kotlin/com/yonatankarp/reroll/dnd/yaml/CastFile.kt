package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * How a spell is cast in a fight, as the rules play it: the part of the turn it takes, whom it reaches, how it
 * resolves, for darts how many, whether it spends a spell slot, for a Reaction what it answers, and whether it is cast
 * only [betweenFights].
 */
internal class Cast(
    val time: Spell.CastingTime,
    val aim: Aim,
    val resolved: SpellResolved,
    val darts: Int?,
    val slot: Boolean,
    val roughGround: Boolean = false,
    val trigger: Spell.Trigger? = null,
    val betweenFights: Boolean = false,
)

// One part of what casting costs: a part of the turn, or the spell slot.
private enum class CastingCost { Action, BonusAction, Reaction, Slot }

private val CASTING_COSTS = mapOf(
    "action" to CastingCost.Action,
    "bonusAction" to CastingCost.BonusAction,
    "reaction" to CastingCost.Reaction,
    "slot" to CastingCost.Slot,
)

private val TIMES = mapOf(
    CastingCost.Action to Spell.CastingTime.Action,
    CastingCost.BonusAction to Spell.CastingTime.BonusAction,
    CastingCost.Reaction to Spell.CastingTime.Reaction,
)

/**
 * A spell's activation: its cost of one part of the turn and the slot, whom it reaches, how it resolves, its darts, and
 * the ground its area roughens ([ROUGH_GROUND]).
 * A Reaction plays as one taken when an attack roll hits the caster or when it takes damage from a creature
 * ([REACTION_TRIGGER]); turning another spell aside is told and left off.
 * A spell attack at a touch is a melee spell attack. An activation kept for outside a fight (`outOfCombat: true`) is cast
 * only between fights; one kept for a scene's checks (`outOfCombat: scene`) is told. Any other cost or trigger, and every
 * other key, are told, and the spell does not play.
 */
internal val CAST: Reads<Cast> = Keys.map { cast() }

/**
 * How a spell's caster moves what it left on a creature, as Hunter's Mark's or Hex's mark, read as [CAST] reads a cast
 * besides `remark`, which says it moves what the spell left rather than casting anything new.
 */
internal val MARK_MOVE: Reads<Cast> = Keys.map {
    val remark = required("remark", Values.trueOrFalse)
    if (remark == false) refuse("remark", Problem.NotOneOf(listOf("true")))
    cast("remark")?.takeIf { remark == true }
}

// A cast, as CAST says, with the keys its caller [reads] besides.
private fun Keys.cast(vararg reads: String): Cast? {
    val cost = required("cost", every(CASTING_COST))
    val trigger = optional("trigger", REACTION_TRIGGER)
    val aim = required("targeting", AIM)
    val resolved = required("resolution", SPELL_RESOLUTION)
    val darts = optional("projectiles", Values.whole(least = 1))
    val ground = if (has("area")) required("area", ROUGH_GROUND) else null
    optional("label", Values.words)
    val betweenFights = written("outOfCombat") == Yaml.TrueOrFalse(true)
    if (betweenFights) optional("outOfCombat", Values.trueOrFalse)
    val read = if (betweenFights) arrayOf("outOfCombat", *reads) else reads
    val other = tells {
        notPlayed(*KnownKeys.activation.without("trigger", "label", "projectiles", "area", *read))
    }
    val time = cost?.let { parts -> parts.mapNotNull(TIMES::get).singleOrNull() ?: tellAt("cost", "cost") }
    val reacts = time == Spell.CastingTime.Reaction
    when {
        reacts && trigger == null && !has("trigger") -> tellAt("cost", "reaction")
        !reacts && trigger != null -> tellAt("trigger", "trigger")
    }
    // A Reaction is taken when its trigger comes, and nothing else has a trigger.
    val triggered = if (reacts) trigger != null else !has("trigger")
    val groundRead = !has("area") || ground != null
    return if (time != null && aim != null && resolved != null && triggered && groundRead && !other) {
        Cast(time, aim, resolved, darts, CastingCost.Slot in cost.orEmpty(), ground != null, trigger.takeIf { reacts }, betweenFights)
    } else {
        null
    }
}

private val CASTING_COST: Reads<CastingCost> = { value, at, found ->
    when (value) {
        // A use of a pool, or gold spent.
        is Yaml.Mapping -> Keys.map<CastingCost> {
            notPlayed("resource", "count", "gold")
            null
        }(value, at, found)
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            Values.oneOf(CASTING_COSTS)(value, at, found)
    }
}

/**
 * A Reaction's trigger: being hit by an attack roll, or taking damage from a creature (`damaged`), exactly one of them,
 * and whether the caster must see the creature behind it (`seen`, a creature that hit or damaged it). Being targeted by
 * a named spell besides is told and left off; any other trigger is told, and nothing is read.
 */
private val REACTION_TRIGGER: Reads<Spell.Trigger> = Keys.map {
    val hit = optional("hitByAttack", Values.trueOrFalse) == true
    val damaged = optional("damaged", Values.trueOrFalse) == true
    val seen = optional("seen", Values.trueOrFalse) == true
    notPlayed("targetedBySpell")
    val other = tells {
        notPlayed(
            "melee", "spellTargets", "spellCast", "teleports", "afterHit", "forgo", "alsoCompanion", "forgoAdvantage",
            "gainsAdvantage", "fixedRoll", "sneakAttack", "following", "ownTurn", "charge", "dealing", "withFeature", "near",
            "sameRoll", "marked", "replacesHit", "hitOnly", "critical", "onCritical", "allyAttacked", "allyHit", "holding",
            "attacked", "noAdvantage", "damagedBy", "before", "bloodied", "ranged", "within", "rolled", "struck",
            "missed", "foeHitsOther", "otherDamaged", "entersReach", "endsMove", "turnStart", "frightened", "ownSave",
            "allySave", "conditions", "endured", "dueledDamages", "turnEnds", "foeAttacks", "bySpell", "concentrationSave",
            "studied", "falls", "inspirationSpent", "hitDamages", "initiative", "commanded",
        )
    }
    val on = when {
        hit && damaged -> tellWhole("trigger")
        hit -> Spell.Trigger.On.Hit
        damaged -> Spell.Trigger.On.Damaged
        else -> null
    }
    if (on == null && !other && !(hit && damaged)) tellWhole("trigger")
    on?.takeIf { !other }?.let { Spell.Trigger(it, seen) }
}

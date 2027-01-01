package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * How a spell is cast in a fight, as the rules play it: the part of the turn it takes, whom it reaches, how it
 * resolves, for darts how many, whether it spends a spell slot, for a Reaction what it answers, whether it is cast
 * only [betweenFights], and the least level of a second slot it spends besides its own ([secondSlot]).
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
    val secondSlot: Spell.Level? = null,
)

// One part of what casting costs: a part of the turn, the spell slot, or a second slot of a least level.
private sealed interface CastingCost {
    data object Action : CastingCost

    data object BonusAction : CastingCost

    data object Reaction : CastingCost

    data object Slot : CastingCost

    class SlotOf(val level: Spell.Level) : CastingCost
}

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
 * the ground its area roughens ([ROUGH_GROUND]). A second slot is a cost part with its least level (`{ slot: 4 }`), beside
 * the spell's own slot, as Contingency spends the stored spell's; a second slot without the spell's own, or more than
 * one, is told.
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
    val seconds = cost.orEmpty().filterIsInstance<CastingCost.SlotOf>()
    val second = seconds.singleOrNull()?.level
    val secondRead = seconds.isEmpty() || (second != null && CastingCost.Slot in cost.orEmpty())
    if (!secondRead) tellAt("cost", "secondSlot")
    val reacts = time == Spell.CastingTime.Reaction
    when {
        reacts && trigger == null && !has("trigger") -> tellAt("cost", "reaction")
        !reacts && trigger != null -> tellAt("trigger", "trigger")
    }
    // A Reaction is taken when its trigger comes, and nothing else has a trigger.
    val triggered = if (reacts) trigger != null else !has("trigger")
    val groundRead = !has("area") || ground != null
    return if (time != null && aim != null && resolved != null && triggered && groundRead && secondRead && !other) {
        Cast(time, aim, resolved, darts, CastingCost.Slot in cost.orEmpty(), ground != null, trigger.takeIf { reacts }, betweenFights, second)
    } else {
        null
    }
}

private val CASTING_COST: Reads<CastingCost> = { value, at, found ->
    when (value) {
        // A second slot of a least level, a use of a pool, or gold spent.
        is Yaml.Mapping -> Keys.map<CastingCost> {
            notPlayed("resource", "count", "gold")
            optional("slot", Values.whole(least = 1, most = 9))?.takeIf { allPlayed }?.let { CastingCost.SlotOf(Spell.Level.of(it)) }
        }(value, at, found)
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            Values.oneOf(CASTING_COSTS)(value, at, found)
    }
}

/**
 * A Reaction's trigger: being hit by an attack roll, or taking damage from a creature (`damaged`), exactly one of them,
 * and whether the caster must see the creature behind it (`seen`, a creature that hit or damaged it), and besides, being
 * targeted by the spell it names (`targetedBySpell`); any other trigger is told, and nothing is read.
 */
private val REACTION_TRIGGER: Reads<Spell.Trigger> = Keys.map {
    val hit = optional("hitByAttack", Values.trueOrFalse) == true
    val damaged = optional("damaged", Values.trueOrFalse) == true
    val seen = optional("seen", Values.trueOrFalse) == true
    val targetedBy = optional("targetedBySpell", Values.contentId)?.let(Spell::Id)
    val other = tells {
        notPlayed(*KnownKeys.trigger.without("hitByAttack", "damaged", "seen", "targetedBySpell"))
    }
    val on = when {
        hit && damaged -> tellWhole("trigger")
        hit -> Spell.Trigger.On.Hit
        damaged -> Spell.Trigger.On.Damaged
        else -> null
    }
    if (on == null && !other && !(hit && damaged)) tellWhole("trigger")
    on?.takeIf { !other }?.let { Spell.Trigger(it, seen, targetedBy) }
}

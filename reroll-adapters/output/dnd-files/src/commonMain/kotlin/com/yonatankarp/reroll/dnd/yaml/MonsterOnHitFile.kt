package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.monster.Monster.Action.OnHit
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.system.Found
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * What a stat block's hit leaves on its target besides its damage, every effect of its `onHit` read in its printed
 * order, each as [HIT_EFFECT] reads it. A list with any effect that does not play, or that is not written as the rules
 * read it, is told whole by `onHit` and none of it plays, so no part of a list plays without the rest.
 */
internal val MONSTER_ON_HIT: Reads<List<OnHit>> = { value, at, found ->
    val apart = Found()
    val read = Values.list(HIT_EFFECT)(value, at, apart)
    val whole = apart.flaws.isEmpty() && apart.notPlayed.isEmpty() && apart.refusing.isEmpty() && read?.size == partsOf(value)
    read?.takeIf { whole && it.isNotEmpty() } ?: null.also { found.notPlayed += NotPlayedYet(at, "onHit") }
}

/**
 * One effect a stat block's hit leaves, as the rules play it: knocked Prone (`applyCondition: prone`), only where the
 * target is no larger than its `maxSize`, if written; another condition until a turn starts or ends, as [afflicted]
 * reads it; pushed straight away from the attacker (`forcedMove`), as a failed save's push is read; or a modifier that
 * hinders it, as [HIT_MODIFIER] reads it. Any other effect is told.
 */
private val HIT_EFFECT: Reads<OnHit> = kinded(
    mapOf(
        "applyCondition" to { if (writtenText("condition") == "prone") knockedProne() else afflicted() },
        "forcedMove" to { pushed()?.let { OnHit.PushedAway(it.feet, it.largest) } },
        "modifier" to { modifierEffect(HIT_MODIFIER) },
    ),
    KnownKinds.effects,
)

/**
 * What a hit's `modifier` leaves, given how long it lasts: Advantage on the next attack roll against the target, or
 * Disadvantage on its own next one, until a turn starts or ends as [MONSTER_MOMENTS] reads it; or damage once at the end
 * of its turn, until the end of the monster's next turn (`yourNextTurnEnd`). Any other modifier, or time, is told.
 */
private val HIT_MODIFIER: Reads<(Lasts) -> OnHit?> = kinded(
    mapOf(
        "advantage" to { if (opensOnce()) { lasts -> momentOf(lasts)?.let(OnHit::OpenToTheNextAttack) } else null },
        "disadvantage" to { if (hampersOnce()) { lasts -> momentOf(lasts)?.let(OnHit::HampersItsNextAttack) } else null },
        "lingeringDamage" to {
            lingering()?.let { dealt -> { lasts -> OnHit.DamageAtItsTurnEnd(dealt.dice, dealt.type).takeIf { lasts == YOUR_NEXT_TURN_END } } }
        },
    ),
    KnownKinds.modifiers,
)

private val YOUR_NEXT_TURN_END = Lasts.Until("yourNextTurnEnd")

// The moment a time written as `until` names, of those a monster's effects last to; none for any other time.
private fun momentOf(lasts: Lasts) = (lasts as? Lasts.Until)?.let { MONSTER_MOMENTS[it.moment] }

// Prone, kept until the creature stands up, as Prone always is: a time written beside it (`minutes`) is not kept. A
// repeated save, an end by damage, and any other piece is told.
private fun Keys.knockedProne(): OnHit? {
    val condition = required("condition", Values.oneOf(Words.conditions))
    val largest = optional("maxSize", Values.oneOf(Words.sizeOf))
    val lasts = optional("duration", LASTS)
    val other = tells {
        notPlayedWhenTrue("repeatSave", "endsOnDamage")
        notPlayed(*HIT_CONDITION_PIECES)
    }
    val untilItStands = when (lasts) {
        null, Lasts.Instant, is Lasts.Minutes -> true
        is Lasts.Concentration, is Lasts.Until, Lasts.Described -> tellAt("duration", "duration") ?: false
    }
    return OnHit.KnockedProne(largest).takeIf { condition == Condition.Prone && untilItStands && !other }
}

// A condition but Prone and Grappled kept until the start or the end of the monster's next turn (`until:
// yourNextTurnStart`, `yourNextTurnEnd`) or the end of the target's own (`itsNextTurnEnd`). Any other time, a size limit,
// a repeated save, an end by damage, and any other piece is told.
private fun Keys.afflicted(): OnHit? {
    val condition = required("condition", Values.oneOf(Words.conditions))
    val lasts = optional("duration", LASTS)
    val other = tells {
        notPlayedWhenTrue("repeatSave", "endsOnDamage")
        notPlayed("maxSize", *HIT_CONDITION_PIECES)
    }
    // A grapple's hold needs its escape DC and the rest of a grapple's shape, read apart.
    if (condition == Condition.Grappled) tellAt("condition", "condition")
    val until = (lasts as? Lasts.Until)?.let { MONSTER_MOMENTS[it.moment] } ?: tellAt("duration", "duration")
    return if (condition != null && condition != Condition.Grappled && until != null && !other) OnHit.Afflicted(condition, until) else null
}

// The pieces a condition a hit gives may be written with beside its condition, size limit, time, repeated save and end
// by damage, none of which the rules play on a hit.
private val HIT_CONDITION_PIECES = arrayOf(
    "shake", "saveOnDamage", "cantStand", "secondFailure", "endSave", "hpAtMost", "hpAbove", "option", "flee", "actionSave",
    "escape", "failExhaustion", "clings", "web", "endsOnSpell", "endsOn", "endsInLight", "untilIncapacitated",
    "casterIncapacitated", "banish", "immuneWith", "endsWith", "escapeDc",
)

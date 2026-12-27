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
 * target is no larger than its `maxSize`, if written. Any other effect is told.
 */
private val HIT_EFFECT: Reads<OnHit> = kinded(mapOf("applyCondition" to { knockedProne() }), KnownKinds.effects)

// Prone, kept until the creature stands up, as Prone always is: a time written beside it (`minutes`) is not kept. Any
// other condition, a repeated save, an end by damage, and any other piece is told.
private fun Keys.knockedProne(): OnHit? {
    val condition = required("condition", Values.oneOf(Words.conditions))
    val largest = optional("maxSize", Values.oneOf(Words.sizeOf))
    val lasts = optional("duration", LASTS)
    val other = tells {
        notPlayedWhenTrue("repeatSave", "endsOnDamage")
        notPlayed(*HIT_CONDITION_PIECES)
    }
    if (condition != null && condition != Condition.Prone) tellAt("condition", "condition")
    val untilItStands = when (lasts) {
        null, Lasts.Instant, is Lasts.Minutes -> true
        is Lasts.Concentration, is Lasts.Until, Lasts.Described -> tellAt("duration", "duration") ?: false
    }
    return OnHit.KnockedProne(largest).takeIf { condition == Condition.Prone && untilItStands && !other }
}

// The pieces a condition a hit gives may be written with beside its condition, size limit, time, repeated save and end
// by damage, none of which the rules play on a hit.
private val HIT_CONDITION_PIECES = arrayOf(
    "shake", "saveOnDamage", "cantStand", "secondFailure", "endSave", "hpAtMost", "hpAbove", "option", "flee", "actionSave",
    "escape", "failExhaustion", "clings", "web", "endsOnSpell", "endsOn", "endsInLight", "untilIncapacitated",
    "casterIncapacitated", "banish", "immuneWith", "endsWith", "escapeDc",
)

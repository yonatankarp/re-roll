package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Afflicts

/**
 * A condition a failed save gives, as the rules play it, as Sleep's: held with Concentration, ended by damage or by
 * being shaken out of it, saved against again at the end of each turn, and a worse condition, held the same way, on a
 * second failure. Any other effect, and any other way a condition is given, lasts or ends, is told and does not play.
 */
internal val AFFLICTION: Reads<Afflicts> = kinded(mapOf("applyCondition" to { afflicts() }), KnownKinds.effects)

private fun Keys.afflicts(): Afflicts? {
    val condition = required("condition", Values.oneOf(Words.conditions))
    val held = optional("duration", LASTS)?.let(::heldWithConcentration)
    val repeated = optional("repeatSave", Values.trueOrFalse) == true
    val shaken = optional("shake", Values.trueOrFalse) == true
    val endsOnDamage = optional("endsOnDamage", Values.trueOrFalse) == true
    val worse = optional("secondFailure", WORSE)
    val other = tells {
        notPlayed(
            "endSave", "hpAtMost", "hpAbove", "option", "flee", "cantStand", "actionSave", "escape", "failExhaustion",
            "clings", "web", "maxSize", "endsOnSpell", "endsOn", "endsInLight", "untilIncapacitated", "casterIncapacitated",
            "saveOnDamage", "banish",
        )
    }
    if (held == null) tellAt("duration", "duration")
    if (!repeated || !shaken || !endsOnDamage || !has("secondFailure")) tellWhole("applyCondition")
    return if (condition != null && held != null && repeated && shaken && endsOnDamage && worse != null && !other) {
        Afflicts(condition, worse)
    } else {
        null
    }
}

// The worse condition of a second failure, held with Concentration and ended by damage too.
private val WORSE: Reads<Condition> = Keys.map {
    val condition = required("condition", Values.oneOf(Words.conditions))
    val held = optional("duration", LASTS)?.let(::heldWithConcentration)
    val endsOnDamage = optional("endsOnDamage", Values.trueOrFalse) == true
    val other = tells { notPlayed("count") }
    if (held == null) tellAt("duration", "duration")
    if (!endsOnDamage) tellWhole("secondFailure")
    condition?.takeIf { held != null && endsOnDamage && !other }
}

private fun heldWithConcentration(lasts: Lasts): Lasts.Concentration? = when (lasts) {
    is Lasts.Concentration -> lasts
    Lasts.Instant, Lasts.Minutes, is Lasts.Until, Lasts.Described -> null
}

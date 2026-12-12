package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Afflicts
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * One condition a failed save gives, held with Concentration and saved against again at the end of each turn, as the
 * rules play it: as Sleep's, ended by damage or by being shaken out of it, with a worse condition on a second failure;
 * or as Hideous Laughter's, saved against again with Advantage when damage hurts, and Prone it cannot end by standing
 * ([Afflicted.cantStand]). Any other effect, and any other way a condition is given, lasts or ends, is told and does
 * not play.
 */
internal val AFFLICTION: Reads<Afflicted> = kinded(mapOf("applyCondition" to { afflicted() }), KnownKinds.effects)

/** One condition a failed save gives, read: what ends it, its [worse] condition, and whether it [cantStand]. */
internal class Afflicted(
    val condition: Condition,
    val worse: Condition?,
    val endsOnDamage: Boolean,
    val shaken: Boolean,
    val savesOnDamage: Boolean,
    val cantStand: Boolean,
)

private fun Keys.afflicted(): Afflicted? {
    val condition = required("condition", Values.oneOf(Words.conditions))
    val held = optional("duration", LASTS)?.let(::heldWithConcentration)
    val repeated = optional("repeatSave", Values.trueOrFalse) == true
    val shaken = optional("shake", Values.trueOrFalse) == true
    val endsOnDamage = optional("endsOnDamage", Values.trueOrFalse) == true
    val savesOnDamage = optional("saveOnDamage", WITH_ADVANTAGE) == true
    val cantStand = optional("cantStand", Values.trueOrFalse) == true
    val worse = optional("secondFailure", WORSE)
    val other = tells {
        notPlayed(
            "endSave", "hpAtMost", "hpAbove", "option", "flee", "actionSave", "escape", "failExhaustion", "clings", "web",
            "maxSize", "endsOnSpell", "endsOn", "endsInLight", "untilIncapacitated", "casterIncapacitated", "banish",
        )
    }
    if (held == null) tellAt("duration", "duration")
    val asSleep = shaken && endsOnDamage && has("secondFailure") && !savesOnDamage
    val asLaughter = savesOnDamage && !shaken && !endsOnDamage && !has("secondFailure")
    if (!repeated || !(asSleep || asLaughter)) tellWhole("applyCondition")
    if (cantStand && condition != Condition.Prone) tellAt("cantStand", "cantStand")
    val fits = repeated && (asSleep && worse != null || asLaughter) && (!cantStand || condition == Condition.Prone)
    return if (condition != null && held != null && fits && !other) {
        Afflicted(condition, worse, endsOnDamage, shaken, savesOnDamage, cantStand)
    } else {
        null
    }
}

/**
 * The conditions a failed save gives, [pieces] read one by one, as one affliction: each held and ended the same way
 * and, with more than one, with no worse condition. Prone the creature cannot end by standing plays only beside
 * Incapacitated from the same save, which ends with it and keeps it from standing anyway. Anything else is told.
 */
internal fun Keys.afflictionOf(pieces: List<Afflicted>): Afflicts? {
    val first = pieces.firstOrNull() ?: return null
    val alike = pieces.all {
        it.worse == first.worse && it.endsOnDamage == first.endsOnDamage && it.shaken == first.shaken &&
            it.savesOnDamage == first.savesOnDamage
    }
    val conditions = pieces.map { it.condition }
    val distinct = conditions.distinct() == conditions
    val standing = pieces.none { it.cantStand } || Condition.Incapacitated in conditions
    val worseAlone = first.worse == null || pieces.size == 1
    if (!alike || !distinct || !standing || !worseAlone) return tellAt("onFail", "onFail")
    return Afflicts(conditions, first.worse, first.endsOnDamage, first.shaken, first.savesOnDamage)
}

// A save again when damage hurts, with Advantage; one without it is told.
private val WITH_ADVANTAGE: Reads<Boolean> = { value, at, found ->
    when (value) {
        is Yaml.TrueOrFalse -> null.also { if (value.value) found.notPlayed += NotPlayedYet(at, "saveOnDamage") }
        null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, Yaml.Nothing ->
            Values.oneOf(mapOf("advantage" to true))(value, at, found)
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
    Lasts.Instant, is Lasts.Minutes, is Lasts.Until, Lasts.Described -> null
}

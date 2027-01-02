package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Afflicts
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * One condition a failed save gives, held with Concentration, as the rules play it: saved against again at the end of
 * each turn, as Hold Person's with nothing else ending it, as Sleep's ended by damage or by being shaken out of it, with
 * a worse condition on a second failure, or as Hideous Laughter's saved against again with Advantage when damage hurts,
 * and Prone it cannot end by standing ([Afflicted.cantStand]); or, as Entangle's, broken free of with the creature's own
 * check of a skill and its ability ([Afflicted.breaksFree]); or, as Charm Person's, ended only by damage, a shake where
 * written, or its time. A creature immune to the condition it is given
 * [Afflicted.immuneWith] is not given it either: written `immuneWith: <condition>`. One written `endsWith: <condition>`
 * ([Afflicted.endsWith]) lasts only while the target has that one from the same save, so a creature immune to that one
 * never has it, and a cure that ends that one ends it too. One written to last so many whole `minutes` with no
 * Concentration lasts them whatever its caster does ([Afflicted.minutes]), with no worse condition. One [picked] by its caster from others under
 * its `option` reads that key as its name. Any other way a condition is given, lasts or ends is told and does not play.
 */
internal class Afflicted(
    val condition: Condition,
    val worse: Condition?,
    val endsOnDamage: Boolean,
    val shaken: Boolean,
    val savesOnDamage: Boolean,
    val cantStand: Boolean,
    val breaksFree: Skill?,
    val immuneWith: Condition?,
    val endsWith: Condition?,
    val minutes: Int? = null,
    val savesAgain: Boolean = true,
    val endsOnCasterSideDamage: Boolean = false,
) : Failure

internal fun Keys.afflicted(picked: Boolean = false): Afflicted? {
    val condition = required("condition", Values.oneOf(Words.conditions))
    val lasting = optional("duration", LASTS)
    // A worse condition is kept with no end but Concentration, damage or a shake, so it plays only beside Concentration.
    val minutes = (lasting as? Lasts.Minutes)?.let { wholeMinutes(it.minutes) }?.takeUnless { has("secondFailure") }
    val held = lasting?.let(::heldWithConcentration) ?: minutes?.let { Lasts.Minutes(it.toDouble()) }
    val repeated = optional("repeatSave", Values.trueOrFalse) == true
    val shaken = optional("shake", Values.trueOrFalse) == true
    val endsOnDamage = optional("endsOnDamage", Values.trueOrFalse) == true
    val savesOnDamage = optional("saveOnDamage", WITH_ADVANTAGE) == true
    val cantStand = optional("cantStand", Values.trueOrFalse) == true
    val worse = optional("secondFailure", WORSE)
    val breaksFree = optional("escape", ESCAPE)
    val endsWith = optional("endsWith", Values.oneOf(Words.conditions))
    val immuneWith = optional("immuneWith", Values.oneOf(Words.conditions))
    if (picked) optional("option", Values.text)
    val other = tells {
        if (!picked) notPlayed("option")
        notPlayed(
            "endSave", "hpAtMost", "hpAbove", "flee", "actionSave", "failExhaustion", "clings", "web",
            "maxSize", "endsOnSpell", "endsOn", "endsInLight", "untilIncapacitated", "casterIncapacitated", "banish", "escapeDc",
        )
    }
    if (held == null) tellAt("duration", "duration")
    val asSleep = shaken && endsOnDamage && has("secondFailure") && !savesOnDamage
    val asLaughter = savesOnDamage && !shaken && !endsOnDamage && !has("secondFailure")
    // A hold is ended by nothing but its saves: a save again on damage, even one told, keeps a condition from reading as one.
    val asHold = !shaken && !endsOnDamage && !has("saveOnDamage") && !has("secondFailure") && !cantStand
    val asEntangle = !repeated && !shaken && !endsOnDamage && !savesOnDamage && !has("secondFailure") && !cantStand
    val savedAgain = repeated && !has("escape") && (asSleep || asLaughter || asHold)
    val heldTillFree = has("escape") && asEntangle
    // A charm: nothing but damage, a shake or its time ends it. One its caster picks among others, as Eyebite's sleep,
    // is told, as the rest of such a spell doesn't play.
    // The SRD prints each such Charmed as ended by damage from the caster's own side alone, which the file writes as it
    // writes any damage's end; any other condition ends with any damage.
    val tillHurt = !picked && !repeated && endsOnDamage && !has("escape") && !has("saveOnDamage") && !has("secondFailure") && !cantStand
    val bySide = tillHurt && condition == Condition.Charmed
    if (!savedAgain && !heldTillFree && !tillHurt) tellWhole("applyCondition")
    if (cantStand && condition != Condition.Prone) tellAt("cantStand", "cantStand")
    val keptTillSaved = savedAgain && ((asSleep && worse != null) || asLaughter || asHold) &&
        (!cantStand || condition == Condition.Prone)
    val fits = keptTillSaved || (heldTillFree && breaksFree != null) || tillHurt
    return if (condition != null && held != null && fits && !other) {
        Afflicted(
            condition, worse, endsOnDamage && !bySide, shaken, savesOnDamage, cantStand, breaksFree, immuneWith, endsWith, minutes,
            savesAgain = !tillHurt, endsOnCasterSideDamage = bySide,
        )
    } else {
        null
    }
}

// A check the creature makes with its action to break free: an ability and a skill of it, against the caster's spell
// save DC; one against another DC, free, or of an ability apart from the skill's is told.
private val ESCAPE: Reads<Skill> = Keys.map {
    val ability = required("ability", Values.oneOf(Words.abilities))
    val skill = optional("skill", Values.oneOf(Words.skills))
    val other = tells {
        notPlayed("dc")
        notPlayedWhenTrue("free")
    }
    if (ability != null && skill?.ability != ability) tellWhole("escape")
    skill?.takeIf { it.ability == ability && !other }
}

/**
 * The conditions a failed save gives, [pieces] read one by one, as one affliction: each held and ended the same way
 * and, with more than one, with no worse condition. Prone the creature cannot end by standing plays only beside
 * Incapacitated from the same save, which ends with it and keeps it from standing anyway. A condition that ends with
 * another plays only where the same save gives that other, and never with Prone, which standing up ends alone. The
 * creatures [spared] the save succeed on it without a roll. Anything else is told.
 */
internal fun Keys.afflictionOf(pieces: List<Afflicted>, spared: List<Spared> = emptyList()): Afflicts? {
    val first = pieces.firstOrNull() ?: return null
    val alike = pieces.all {
        it.worse == first.worse && it.endsOnDamage == first.endsOnDamage && it.shaken == first.shaken &&
            it.savesOnDamage == first.savesOnDamage && it.breaksFree == first.breaksFree && it.minutes == first.minutes &&
            it.savesAgain == first.savesAgain && it.endsOnCasterSideDamage == first.endsOnCasterSideDamage
    }
    val conditions = pieces.map { it.condition }
    val distinct = conditions.distinct() == conditions
    val standing = pieces.none { it.cantStand } || Condition.Incapacitated in conditions
    val worseAlone = first.worse == null || pieces.size == 1
    val tiedWithin = pieces.all { piece -> piece.endsWith.let { it == null || (it != piece.condition && it != Condition.Prone && it in conditions) } }
    if (!alike || !distinct || !standing || !worseAlone || !tiedWithin) return tellAt("onFail", "onFail")
    val immuneWith = pieces.mapNotNull { piece -> piece.immuneWith?.let { piece.condition to it } }.toMap()
    val endsWith = pieces.mapNotNull { piece -> piece.endsWith?.let { piece.condition to it } }.toMap()
    return Afflicts(
        conditions, first.worse, first.endsOnDamage, first.shaken, first.savesOnDamage, first.breaksFree, immuneWith,
        spared.flatMap { it.types }.toSet(), spared.flatMap { it.peoples }.toSet(), spared.any { it.exhaustionImmune },
        endsWith, first.minutes, first.savesAgain, first.endsOnCasterSideDamage,
    )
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

/**
 * The creatures a save spares, succeeding without a roll: those of [types], characters of [peoples] (by species), and
 * those immune to Exhaustion where it spares the [exhaustionImmune].
 */
internal class Spared(val types: Set<CreatureType>, val peoples: Set<String>, val exhaustionImmune: Boolean = false)

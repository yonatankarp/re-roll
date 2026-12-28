package com.yonatankarp.reroll.dnd.view.roll

import com.yonatankarp.reroll.application.port.input.shown.Roll

/**
 * This roll as the DM tells it at the table: how it came out for the party ([Roll.verdict]): a foe's hit or success is
 * harm to the party whatever its die, a Critical Hit by one of the party perfect where [critical], any other hit or
 * success gained, a miss or a failure lost; and one short sentence of it ([Roll.said]), a line of the pool written for
 * that verdict, an attack's naming the thing it was made [with] and [at] whom, any other roll's [who] rolled and what.
 * The face the die came to rest on picks the line, so a roll is always told alike. Never the number it had to reach.
 */
internal fun Roll.told(who: String, critical: Boolean = false, with: String? = null, at: String? = null): Roll {
    val verdict = verdictOf(critical)
    val pool = if (at == null) verdict.rolled else verdict.attacking
    val line = pool[(kept?.face ?: 0) % pool.size]
    val said = line.replace(WHO, who.capitalised).replace(AT_OPENING, at.orEmpty().capitalised)
        .replace(WITH, with ?: label).replace(AT, at.orEmpty())
    return copy(verdict = verdict, said = said)
}

private fun Roll.verdictOf(critical: Boolean): Roll.Verdict = when (outcome) {
    Roll.Outcome.Hit, Roll.Outcome.Success -> when {
        foe -> Roll.Verdict.Harm
        critical -> Roll.Verdict.Perfect
        else -> Roll.Verdict.Gained
    }
    Roll.Outcome.Miss, Roll.Outcome.Failure -> Roll.Verdict.Lost
    Roll.Outcome.None -> Roll.Verdict.Told
}

private val String.capitalised: String get() = replaceFirstChar(Char::uppercaseChar)

/** Who rolled, opening the sentence. */
private const val WHO = "{Who}"
private const val WITH = "{with}"
private const val AT = "{at}"

/** Whom an attack was made at, opening a sentence. */
private const val AT_OPENING = "{At}"

/** The lines for an attack that came out so. */
private val Roll.Verdict.attacking: List<String>
    get() = when (this) {
        Roll.Verdict.Gained -> listOf("The {with} finds {at}.", "The {with} strikes {at}.", "{At} takes the {with}.")
        Roll.Verdict.Perfect -> listOf("A perfect blow. The {with} tears into {at}.", "The {with} finds the gap. {At} reels.")
        Roll.Verdict.Lost -> listOf("The {with} goes wide of {at}.", "{At} turns the {with} aside.", "The {with} finds only air.")
        Roll.Verdict.Harm -> listOf("The {with} bites {at}.", "The {with} catches {at}.", "{At} is struck by the {with}.")
        Roll.Verdict.Told -> listOf("The {with} is tried on {at}.")
    }

/** The lines for any other roll that came out so: a check, a save, or a die rolled for itself. */
private val Roll.Verdict.rolled: List<String>
    get() = when (this) {
        Roll.Verdict.Gained -> listOf("{Who} makes the {with}.", "{Who}'s {with} comes good.")
        Roll.Verdict.Perfect -> listOf("{Who} makes the {with}, and then some.")
        Roll.Verdict.Lost -> listOf("{Who} misses the {with}.", "{Who}'s {with} falls short.")
        Roll.Verdict.Harm -> listOf("{Who} makes the {with}.", "{Who}'s {with} holds against the party.")
        Roll.Verdict.Told -> listOf("{Who} rolls the {with}.")
    }

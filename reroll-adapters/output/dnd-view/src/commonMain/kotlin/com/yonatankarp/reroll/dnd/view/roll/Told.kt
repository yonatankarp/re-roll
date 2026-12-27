package com.yonatankarp.reroll.dnd.view.roll

import com.yonatankarp.reroll.application.port.input.shown.Roll

/**
 * This roll as the DM tells it at the table: how it came out for the party ([Roll.verdict]), a Critical Hit by one of
 * the party where [critical], a foe's hit harm to the party whatever its die; and one sentence of it ([Roll.said]), a
 * line of the pool written for that verdict, an attack's naming who made it, [with] what and [at] whom, any other
 * roll's who rolled and what. The face the die came to rest on picks the line, so a roll is always told alike. Never
 * the number it had to reach.
 */
internal fun Roll.told(critical: Boolean = false, with: String? = null, at: String? = null): Roll {
    val verdict = verdictOf(critical)
    val pool = if (at == null) verdict.rolled else verdict.attacking
    val line = pool[(kept?.face ?: 0) % pool.size]
    val said = line.replace(WHO, actor).replace(WITH, with ?: label).replace(AT, at.orEmpty())
    // A name the game writes in lower case, such as an object's, may open the sentence.
    return copy(verdict = verdict, said = said.replaceFirstChar(Char::uppercaseChar))
}

private fun Roll.verdictOf(critical: Boolean): Roll.Verdict = when (outcome) {
    Roll.Outcome.Hit -> when {
        foe -> Roll.Verdict.Harm
        critical -> Roll.Verdict.Perfect
        else -> Roll.Verdict.Gained
    }
    Roll.Outcome.Success -> Roll.Verdict.Gained
    Roll.Outcome.Miss, Roll.Outcome.Failure -> Roll.Verdict.Lost
    Roll.Outcome.None -> Roll.Verdict.Told
}

private const val WHO = "{who}"
private const val WITH = "{with}"
private const val AT = "{at}"

/** The lines for an attack that came out so. */
private val Roll.Verdict.attacking: List<String>
    get() = when (this) {
        Roll.Verdict.Gained -> listOf("{who}'s {with} finds {at}.", "{who}'s {with} strikes {at}.", "{at} takes {who}'s {with}.")
        Roll.Verdict.Perfect -> listOf("A perfect blow. {who}'s {with} tears into {at}.", "{who}'s {with} finds the gap. {at} reels.")
        Roll.Verdict.Lost -> listOf("{who}'s {with} goes wide of {at}.", "{at} turns {who}'s {with} aside.", "{who}'s {with} finds only air.")
        Roll.Verdict.Harm -> listOf("{who}'s {with} bites {at}.", "{who}'s {with} catches {at}.", "{at} is struck by {who}'s {with}.")
        Roll.Verdict.Told -> listOf("{who} tries the {with} on {at}.")
    }

/** The lines for any other roll that came out so: a check, a save, or a die rolled for itself. */
private val Roll.Verdict.rolled: List<String>
    get() = when (this) {
        Roll.Verdict.Gained -> listOf("{who} makes the {with}.", "{who}'s {with} comes good.")
        Roll.Verdict.Perfect -> listOf("{who} makes the {with}, and then some.")
        Roll.Verdict.Lost -> listOf("{who} misses the {with}.", "{who}'s {with} falls short.")
        Roll.Verdict.Harm -> listOf("{who}'s {with} goes against the party.")
        Roll.Verdict.Told -> listOf("{who} rolls the {with}.")
    }

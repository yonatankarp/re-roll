package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.offered
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.dice.Dice

// The picks a level of a class asks, one at a time, and how a companion makes them.

/**
 * A pick that [level] asks: the [nth] of [choice]'s, from 0, and the [picks] it offers [character], the character as
 * it is with the level's picks before it answered.
 */
internal class PickAhead(
    val level: Level,
    val choice: CharacterClass.Choice,
    val nth: Int,
    val picks: List<Pick>,
    val character: CharacterBuild,
)

/**
 * The next pick that [level] of [characterClass] asks once [answered] are taken: its choices in the order the class
 * asks them, each as many times as it counts, until one offers nothing, which passes over what is left of it, the
 * Ability Score Increase of each feat taken straight after the choice it was taken in; then what the invocations
 * taken there ask, then what the variants picked there ask, alike. None once every pick is answered. [answering]
 * gives the character with some of the level's picks answered.
 */
internal fun Rulebook.nextPick(
    characterClass: CharacterClass,
    level: Level,
    answered: List<CharacterBuild.Answer>,
    answering: (List<CharacterBuild.Answer>) -> CharacterBuild,
): PickAhead? {
    val asked = characterClass.choicesAt(level)
    val offers = { character: CharacterBuild, choice: CharacterClass.Choice ->
        character.offered(choice, characterClass, level, weapons)
    }
    var taken = 0

    // The pick ahead among [choices], walked from the answers taken so far, or none, counting the answers they took.
    fun along(choices: List<CharacterClass.Choice>): PickAhead? =
        when (val walked = walk(choices, { it.count }, answered, taken, answering, offers)) {
            is Walked.Ahead -> PickAhead(level, walked.choice, walked.nth, walked.picks, walked.character)
            is Walked.Through -> {
                taken = walked.taken
                null
            }
        }
    for (choice in asked) {
        val from = taken
        along(listOf(choice))?.let { return it }
        along(answered.subList(from, taken).increasesAsked())?.let { return it }
    }
    return along(asked.thenAsked(answered.take(taken)))
}

/**
 * Whether [answered] are, one by one, a pick [level] of [characterClass] offers where it stands, and no more than it
 * asks: a stored level's answers taken as given could otherwise give what the level never offers.
 */
internal fun Rulebook.asksInTurn(
    characterClass: CharacterClass,
    level: Level,
    answered: List<CharacterBuild.Answer>,
    answering: (List<CharacterBuild.Answer>) -> CharacterBuild,
): Boolean = answered.indices.all { at ->
    nextPick(characterClass, level, answered.take(at), answering)?.picks?.any { it.answer == answered[at] } == true
}

// The Ability Score Increase of each feat among these answers that has one, in the order taken.
private fun List<CharacterBuild.Answer>.increasesAsked(): List<CharacterClass.Choice> =
    flatMap { it.summary.feats }.filter { it.abilityIncrease.isNotEmpty() }.map(CharacterClass.Choice::AbilityIncrease)

// What the picks among [taken] of these choices ask besides: each invocation's, in the order taken, then each
// variant's.
private fun List<CharacterClass.Choice>.thenAsked(taken: List<CharacterBuild.Answer>): List<CharacterClass.Choice> {
    val invocations = taken.flatMap { it.summary.invocation?.asks.orEmpty() }
    val variants = mapNotNull { choice ->
        when (choice) {
            is CharacterClass.Choice.Variant -> choice
            CharacterClass.Choice.Subclass, is CharacterClass.Choice.Cantrips, is CharacterClass.Choice.Spells,
            is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise, is CharacterClass.Choice.WeaponMastery,
            is CharacterClass.Choice.FightingStyle, is CharacterClass.Choice.Invocations, is CharacterClass.Choice.SpellsFrom,
            is CharacterClass.Choice.GeneralFeat, is CharacterClass.Choice.AbilityIncrease,
            -> null
        }
    }.flatMap { choice ->
        taken.flatMap { answer -> answer.summary.variant?.let { choice.asks[it] }.orEmpty() }
    }
    return invocations + variants
}

/** Every pick that [level] of [characterClass] asks, made as a companion makes them. */
internal fun Rulebook.picksByPolicy(
    characterClass: CharacterClass,
    level: Level,
    dice: Dice,
    answering: (List<CharacterBuild.Answer>) -> CharacterBuild,
): List<CharacterBuild.Answer> {
    val answered = mutableListOf<CharacterBuild.Answer>()
    while (true) {
        val ahead = nextPick(characterClass, level, answered, answering) ?: return answered
        answered += policyPick(ahead, characterClass, dice).answer
    }
}

/**
 * A companion's pick: one of those it prefers, if any is on offer, else any, drawn alike. It prefers to master the
 * weapons it would start with, so the mastery gets used, spells that act, cast or learned for the story, over those
 * that only tell, a feature's first variant, and invocations whose content plays more than it tells. A level's feat
 * and its increase draw nothing: the feat that raises most, the first of equals, and the ability its class needs most
 * of those on offer.
 */
internal fun Rulebook.policyPick(ahead: PickAhead, characterClass: CharacterClass, dice: Dice): Pick {
    val preferred = when (ahead.choice) {
        is CharacterClass.Choice.GeneralFeat, is CharacterClass.Choice.AbilityIncrease -> return chosenOutright(ahead, characterClass)
        is CharacterClass.Choice.WeaponMastery -> {
            val gear = startingGear(characterClass, ahead.character.abilities)
            ahead.picks.filter { pick ->
                when (pick) {
                    is Pick.Mastery -> pick.weapon in gear
                    is Pick.Subclass, is Pick.LearnedSpell, is Pick.Proficiency, is Pick.Expertise,
                    is Pick.FightingStyle, is Pick.Variant, is Pick.Invocation, is Pick.GeneralFeat, is Pick.Increase,
                    -> false
                }
            }
        }
        is CharacterClass.Choice.Variant -> ahead.picks.take(1)
        is CharacterClass.Choice.Cantrips, is CharacterClass.Choice.Spells, is CharacterClass.Choice.SpellsFrom ->
            ahead.picks.filter { pick ->
                when (pick) {
                    is Pick.LearnedSpell -> pick.spell.acts
                    is Pick.Subclass, is Pick.Mastery, is Pick.Proficiency, is Pick.Expertise, is Pick.FightingStyle,
                    is Pick.Variant, is Pick.Invocation, is Pick.GeneralFeat, is Pick.Increase,
                    -> false
                }
            }
        is CharacterClass.Choice.Invocations -> ahead.picks.filter { pick ->
            when (pick) {
                is Pick.Invocation -> !pick.invocation.tells
                is Pick.Subclass, is Pick.LearnedSpell, is Pick.Mastery, is Pick.Proficiency, is Pick.Expertise,
                is Pick.FightingStyle, is Pick.Variant, is Pick.GeneralFeat, is Pick.Increase,
                -> false
            }
        }
        CharacterClass.Choice.Subclass, is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise,
        is CharacterClass.Choice.FightingStyle,
        -> emptyList()
    }
    val pool = preferred.ifEmpty { ahead.picks }
    return pool[dice.below(pool.size)]
}

/**
 * The pick a level's feat or its increase takes for a companion, and suggests to the player: the feat that raises the
 * most, as Ability Score Improvement, the first of equals; the ability [characterClass] needs most of those offered.
 */
internal fun chosenOutright(ahead: PickAhead, characterClass: CharacterClass): Pick = ahead.picks.minBy { pick ->
    when (pick) {
        is Pick.GeneralFeat -> -pick.feat.increases
        is Pick.Increase -> characterClass.priority.indexOf(pick.ability)
        is Pick.Subclass, is Pick.LearnedSpell, is Pick.Mastery, is Pick.Proficiency, is Pick.Expertise,
        is Pick.FightingStyle, is Pick.Variant, is Pick.Invocation,
        -> 0
    }
}

/** Where a walk through some choices stopped: at a pick still to answer, or past them all. */
internal sealed interface Walked<out C, out P> {
    /** The [nth] pick of [choice], from 0, offering [picks] to [character], the character with the picks before it. */
    class Ahead<out C, out P>(val choice: C, val nth: Int, val picks: List<P>, val character: CharacterBuild) : Walked<C, P>

    /** Every pick of the choices answered, by the first [taken] answers. */
    class Through(val taken: Int) : Walked<Nothing, Nothing>
}

/**
 * Walks [choices] in order from the answer at [start] of [answered], each choice as many times as [count] says, until
 * one [offers] nothing, which passes over what is left of it: the first pick not yet answered, or how many answers the
 * choices took. [answering] gives the character with the first so many of [answered].
 */
internal fun <C, P> walk(
    choices: List<C>,
    count: (C) -> Int,
    answered: List<CharacterBuild.Answer>,
    start: Int,
    answering: (List<CharacterBuild.Answer>) -> CharacterBuild,
    offers: (CharacterBuild, C) -> List<P>,
): Walked<C, P> {
    var taken = start
    for (choice in choices) {
        for (nth in 0 until count(choice)) {
            val character = answering(answered.take(taken))
            val picks = offers(character, choice)
            if (picks.isEmpty()) break
            if (taken == answered.size) return Walked.Ahead(choice, nth, picks, character)
            taken++
        }
    }
    return Walked.Through(taken)
}

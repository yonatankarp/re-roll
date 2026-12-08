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
 * asks them, each as many times as it counts, until one offers nothing, which passes over what is left of it; then
 * what the invocations taken there ask, then what the variants picked there ask, alike. None once every pick is
 * answered. [answering] gives the character with some of the level's picks answered.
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
    val walked = when (val own = walk(asked, { it.count }, answered, 0, answering, offers)) {
        is Walked.Ahead -> own
        is Walked.Through -> walk(asked.thenAsked(answered.take(own.taken)), { it.count }, answered, own.taken, answering, offers)
    }
    return when (walked) {
        is Walked.Ahead -> PickAhead(level, walked.choice, walked.nth, walked.picks, walked.character)
        is Walked.Through -> null
    }
}

// What the picks among [taken] of these choices ask besides: each invocation's, in the order taken, then each
// variant's.
private fun List<CharacterClass.Choice>.thenAsked(taken: List<CharacterBuild.Answer>): List<CharacterClass.Choice> {
    val invocations = taken.flatMap { answer ->
        when (answer) {
            is CharacterBuild.Answer.Invocation -> answer.invocation.asks
            is CharacterBuild.Answer.Skills, is CharacterBuild.Answer.Expertise, is CharacterBuild.Answer.Spells,
            is CharacterBuild.Answer.Subclass, is CharacterBuild.Answer.Feats, is CharacterBuild.Answer.Variant,
            is CharacterBuild.Answer.Lineage, is CharacterBuild.Answer.SpellAbility,
            is CharacterBuild.Answer.WeaponMastery, is CharacterBuild.Answer.Abilities,
            -> emptyList()
        }
    }
    val variants = mapNotNull { choice ->
        when (choice) {
            is CharacterClass.Choice.Variant -> choice
            CharacterClass.Choice.Subclass, is CharacterClass.Choice.Cantrips, is CharacterClass.Choice.Spells,
            is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise, is CharacterClass.Choice.WeaponMastery,
            is CharacterClass.Choice.FightingStyle, is CharacterClass.Choice.Invocations, is CharacterClass.Choice.SpellsFrom,
            -> null
        }
    }.flatMap { choice ->
        taken.flatMap { answer ->
            when (answer) {
                is CharacterBuild.Answer.Variant -> choice.asks[answer.variant].orEmpty()
                is CharacterBuild.Answer.Skills, is CharacterBuild.Answer.Expertise, is CharacterBuild.Answer.Spells,
                is CharacterBuild.Answer.Subclass, is CharacterBuild.Answer.Feats, is CharacterBuild.Answer.Invocation,
                is CharacterBuild.Answer.Lineage, is CharacterBuild.Answer.SpellAbility,
                is CharacterBuild.Answer.WeaponMastery, is CharacterBuild.Answer.Abilities,
                -> emptyList()
            }
        }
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
 * that only tell, a feature's first variant, and invocations whose content plays more than it tells.
 */
internal fun Rulebook.policyPick(ahead: PickAhead, characterClass: CharacterClass, dice: Dice): Pick {
    val preferred = when (ahead.choice) {
        is CharacterClass.Choice.WeaponMastery -> {
            val gear = startingGear(characterClass, ahead.character.abilities)
            ahead.picks.filter { pick ->
                when (pick) {
                    is Pick.Mastery -> pick.weapon in gear
                    is Pick.Subclass, is Pick.LearnedSpell, is Pick.Proficiency, is Pick.Expertise,
                    is Pick.FightingStyle, is Pick.Variant, is Pick.Invocation,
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
                    is Pick.Variant, is Pick.Invocation,
                    -> false
                }
            }
        is CharacterClass.Choice.Invocations -> ahead.picks.filter { pick ->
            when (pick) {
                is Pick.Invocation -> !pick.invocation.tells
                is Pick.Subclass, is Pick.LearnedSpell, is Pick.Mastery, is Pick.Proficiency, is Pick.Expertise,
                is Pick.FightingStyle, is Pick.Variant,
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

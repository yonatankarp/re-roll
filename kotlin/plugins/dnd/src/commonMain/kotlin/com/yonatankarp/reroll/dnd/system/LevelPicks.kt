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
 * asks them, each as many times as it counts, until one offers nothing, which passes over what is left of it. None once
 * every pick is answered. [answering] gives the character with some of the level's picks answered.
 */
internal fun Rulebook.nextPick(
    characterClass: CharacterClass,
    level: Level,
    answered: List<CharacterBuild.Answer>,
    answering: (List<CharacterBuild.Answer>) -> CharacterBuild,
): PickAhead? {
    var taken = 0
    for (choice in characterClass.choicesAt(level)) {
        for (nth in 0 until choice.count) {
            val character = answering(answered.take(taken))
            val picks = character.offered(choice, characterClass, level, weapons)
            if (picks.isEmpty()) break
            if (taken == answered.size) return PickAhead(level, choice, nth, picks, character)
            taken++
        }
    }
    return null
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
 * weapons it would start with, so the mastery gets used, and a feature's first variant.
 */
internal fun Rulebook.policyPick(ahead: PickAhead, characterClass: CharacterClass, dice: Dice): Pick {
    val preferred = when (ahead.choice) {
        is CharacterClass.Choice.WeaponMastery -> {
            val gear = startingGear(characterClass, ahead.character.abilities)
            ahead.picks.filterIsInstance<Pick.Mastery>().filter { it.weapon in gear }
        }
        is CharacterClass.Choice.Variant -> ahead.picks.take(1)
        CharacterClass.Choice.Subclass, is CharacterClass.Choice.Cantrips, is CharacterClass.Choice.Spells,
        is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise, is CharacterClass.Choice.FightingStyle,
        -> emptyList()
    }
    val pool = preferred.ifEmpty { ahead.picks }
    return pool[dice.below(pool.size)]
}

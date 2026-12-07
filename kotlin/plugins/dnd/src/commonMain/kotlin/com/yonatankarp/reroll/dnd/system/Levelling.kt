package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.offered
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// Levelling up: the player's Experience Points, and the party going up a level together, which keeps companions at
// the player's level.

private typealias Levelled = SystemResult<DndEvent, DndFrame, DndResume>

/** The player's character earns [amount] points, and the party goes up once for each level they reach past its own. */
internal fun DndState.xpAwarded(amount: Int): Levelled {
    val level = playerLevel()
    val reached = (xp + amount).level
    return SystemResult(
        events = listOf(Occurrence.Own(DndEvent.XpAwarded(amount))),
        next = List(maxOf(0, reached.value - level.value)) { Next.Run(DndFrame.AdvanceParty) },
    )
}

/** A milestone: the points that reach the player's next level, at least 1; nothing past level 20. */
internal fun DndState.levelledUp(): Levelled {
    val next = playerLevel().next ?: return SystemResult()
    return xpAwarded(maxOf(1, xp.toReach(next)))
}

/**
 * Each living party member whose last class has data for its next level goes up in that class, in the party's order:
 * the others at once, answering what the level asks by the policy, then the player, who is asked.
 */
internal fun DndState.partyAdvanced(dice: Dice): Levelled {
    val events = mutableListOf<Occurrence<DndEvent>>()
    val next = mutableListOf<Next<DndFrame, DndResume>>()
    for (actor in actors.values) {
        val build = actor.build ?: continue
        val untaken = build.then(CharacterBuild.LevelEntry(build.lastClass, emptyList()))
        if (actor.isDead || untaken is CharacterBuild.Result.Refused) continue
        if (actor.id == ActorId.PLAYER) {
            next += Next.Run(DndFrame.BuildStep(actor.id, emptyList()))
        } else {
            events += actor.advanced(build, build.autoAnswered(dice))
        }
    }
    return SystemResult(events = events, next = next)
}

/** The player is asked the level's next choice, or takes the level once it has answered them all. */
internal fun DndState.buildStepped(step: DndFrame.BuildStep): Levelled {
    val actor = actors.getValue(step.actor)
    val build = checkNotNull(actor.build) { "${actor.id.value} has no character to advance" }
    val next = build.nextChoice(step.answered) ?: return SystemResult(events = actor.advanced(build, step.answered))
    val asked = LevelChoice(actor.id, step.answered, next.level, next.choice, next.picks)
    return SystemResult(next = listOf(Next.Ask(Decision(asked.key, actor.id, asked.prompt, asked.options, asked))))
}

/** A pick among what [asked] offers, drawn from all of them alike. */
internal fun levelPolicy(asked: LevelChoice, dice: Dice) = asked.options[dice.below(asked.options.size)].id

private fun DndState.playerLevel(): Level =
    checkNotNull(actors[ActorId.PLAYER]) { "There is no player in the run" }.build?.level ?: Level.of(1)

/** A choice of the level the character goes up to, and what it offers. */
private class ChoiceAhead(val level: Level, val choice: CharacterClass.Choice, val picks: List<Pick>)

/**
 * The next of the level's choices that offers something once [answered] are taken, in the order the class asks them;
 * none when every choice is answered or offers nothing.
 */
private fun CharacterBuild.nextChoice(answered: List<CharacterBuild.Answer>): ChoiceAhead? {
    val characterClass = lastClass
    val level = checkNotNull(classLevels.getValue(characterClass.id).next) { "${characterClass.id} has no level after" }
    var taken = 0
    for (choice in characterClass.choicesAt(level)) {
        val picks = offered(choice, characterClass, level)
        if (picks.isEmpty()) continue
        if (taken == answered.size) return ChoiceAhead(level, choice, picks)
        taken++
    }
    return null
}

/** The level's choices answered as the policy answers them. */
private fun CharacterBuild.autoAnswered(dice: Dice): List<CharacterBuild.Answer> {
    val answered = mutableListOf<CharacterBuild.Answer>()
    while (true) {
        val asked = nextChoice(answered) ?: return answered
        answered += asked.picks[dice.below(asked.picks.size)].answer
    }
}

/** The level taken with [answered], with the Hit Points it adds, a raised Constitution's for every level counted. */
private fun Actor.advanced(build: CharacterBuild, answered: List<CharacterBuild.Answer>): List<Occurrence<DndEvent>> {
    val entry = CharacterBuild.LevelEntry(build.lastClass, answered)
    val after = when (val result = build.then(entry)) {
        is CharacterBuild.Result.Built -> result.build
        is CharacterBuild.Result.Refused -> error("${id.value} can't take $entry: ${result.findings}")
    }
    return listOf(
        Occurrence.Own(DndEvent.CharacterAdvanced(id, entry, hp + after.maxHp - build.maxHp)),
        Occurrence.Told(NarrativeEvent.LevelGained(id)),
    )
}

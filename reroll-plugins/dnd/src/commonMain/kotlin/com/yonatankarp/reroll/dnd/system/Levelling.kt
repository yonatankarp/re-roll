package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.progression.LevelUpHp
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame.BuildStep.HitPointsPick
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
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
internal fun DndState.partyAdvanced(rulebook: Rulebook, dice: Dice): Levelled {
    val events = mutableListOf<Occurrence<DndEvent>>()
    val next = mutableListOf<Next<DndFrame, DndResume>>()
    for (actor in actors.values) {
        val build = actor.build ?: continue
        val untaken = build.then(CharacterBuild.LevelEntry(build.lastClass, emptyList()))
        val refused = when (untaken) {
            is CharacterBuild.Result.Built -> false
            is CharacterBuild.Result.Refused -> true
        }
        if (actor.isDead || refused) continue
        if (actor.id == ActorId.PLAYER) {
            next += Next.Run(DndFrame.BuildStep(actor.id, emptyList()))
        } else {
            val answered = rulebook.picksByPolicy(build.lastClass, build.nextLevel(), dice, build::goingUpWith)
            // A companion rolls only when the run rolls; asked each time, it takes the fixed value.
            events += actor.advanced(build, answered, if (levelUpHp == LevelUpHp.Roll) HitPointsPick.Roll else HitPointsPick.Average, dice)
        }
    }
    return SystemResult(events = events, next = next)
}

/**
 * The player is asked the level's next pick, or once it has answered them all, how it takes the level's Hit Points
 * when the run asks each time; it then takes the level and is asked what more its spellbook prepares.
 */
internal fun DndState.buildStepped(step: DndFrame.BuildStep, rulebook: Rulebook, dice: Dice): Levelled {
    val actor = actors[step.actor] ?: throw Refusal("${step.actor.value} is not in the run to go up a level")
    val build = goingUp(actor)
    if (step.hitPoints != null && levelUpHp != LevelUpHp.Ask) throw Refusal("Only a run that asks picks how Hit Points go up")
    rulebook.checkAskedInTurn(actor.id, build, step.answered)
    val next = rulebook.pickAhead(build, step.answered)
    if (next == null) {
        val pick = step.hitPoints ?: when (levelUpHp) {
            LevelUpHp.Average -> HitPointsPick.Average
            LevelUpHp.Roll -> HitPointsPick.Roll
            LevelUpHp.Ask -> {
                val after = build.goingUpWith(step.answered)
                val asked = HitPointsChoice(actor.id, step.answered)
                val key = "dnd5.5e:build:${actor.id.value}:${build.nextLevel().value}:hitPoints"
                val options = HitPointsChoice.options(after.hitPointsAt(after.levels.lastIndex))
                return SystemResult(next = listOf(Next.Ask(Decision(key, actor.id, "Hit Points at level up.", options, asked))))
            }
        }
        return SystemResult(
            events = actor.preparedBeforeLevel(build, build.lastClass) + actor.advanced(build, step.answered, pick, dice),
            next = listOf(Next.Run(DndFrame.PrepareStep(actor.id, DndFrame.PrepareStep.Reason.Levelled))),
        )
    }
    val asked = LevelChoice(actor.id, step.answered, next.level, next.choice, next.picks, next.nth)
    return SystemResult(next = listOf(Next.Ask(Decision(asked.key, actor.id, asked.prompt, asked.options, asked))))
}

/**
 * The pick a companion would make of what [asked] offers; refused, as the answer would be, where the level's answers
 * are not the picks it asks in turn, or where it asks nothing more or not what [asked] offers.
 */
internal fun DndState.levelPolicy(asked: LevelChoice, rulebook: Rulebook, dice: Dice): Option.Id {
    val build = goingUp(actors[asked.actor] ?: throw Refusal("${asked.actor.value} is not in the run to go up a level"))
    rulebook.checkAskedInTurn(asked.actor, build, asked.answered)
    val ahead = rulebook.pickAhead(build, asked.answered) ?: throw Refusal("${asked.actor.value} has no pick ahead")
    val pick = rulebook.policyPick(ahead, build.lastClass, dice)
    return asked.offered.firstOrNull { it.what == pick }?.option?.id ?: throw Refusal("${asked.actor.value} is not offered $pick")
}

// Refuses [answered] where they are not, one by one, the picks the level [build] goes up to asks, as a damaged save's can be.
private fun Rulebook.checkAskedInTurn(actor: ActorId, build: CharacterBuild, answered: List<CharacterBuild.Answer>) {
    if (!asksInTurn(build.lastClass, build.nextLevel(), answered, build::goingUpWith)) {
        throw Refusal("${actor.value}'s level answers are not the picks it asks in turn: $answered")
    }
}

// The character [actor] goes up from: refused, as a damaged save's stored level choice can ask, where it has none or
// can go no higher in its last class.
private fun goingUp(actor: Actor): CharacterBuild {
    val build = actor.build ?: throw Refusal("${actor.id.value} has no character to advance")
    return when (build.then(CharacterBuild.LevelEntry(build.lastClass, emptyList()))) {
        is CharacterBuild.Result.Built -> build
        is CharacterBuild.Result.Refused -> throw Refusal("${actor.id.value} can't go up a level in ${build.lastClass.id}")
    }
}

private fun DndState.playerLevel(): Level =
    checkNotNull(actors[ActorId.PLAYER]) { "There is no player in the run" }.build?.level ?: Level.of(1)

/** The level after the one [CharacterBuild.lastClass] is at. */
private fun CharacterBuild.nextLevel(): Level =
    checkNotNull(classLevels.getValue(lastClass.id).next) { "${lastClass.id} has no level after" }

/**
 * The build going up a level in its last class with [answered] given there; refused where the build cannot take them,
 * as a damaged save's stored answers can be.
 */
private fun CharacterBuild.goingUpWith(answered: List<CharacterBuild.Answer>): CharacterBuild =
    when (val result = then(CharacterBuild.LevelEntry(lastClass, answered))) {
        is CharacterBuild.Result.Built -> result.build
        is CharacterBuild.Result.Refused -> throw Refusal("${lastClass.id} can't go up a level with $answered: ${result.findings}")
    }

/** The next pick the level [build] goes up to asks, [answered] given. */
private fun Rulebook.pickAhead(build: CharacterBuild, answered: List<CharacterBuild.Answer>): PickAhead? =
    nextPick(build.lastClass, build.nextLevel(), answered, build::goingUpWith)

/**
 * The level taken with [answered], its Hit Points by [pick]: the fixed value, or the Hit Die rolled. It comes with the
 * Hit Points it adds, a raised Constitution's for every level counted.
 */
private fun Actor.advanced(
    build: CharacterBuild,
    answered: List<CharacterBuild.Answer>,
    pick: HitPointsPick,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    val face = when (pick) {
        HitPointsPick.Average -> null
        HitPointsPick.Roll -> dice.roll(build.lastClass.hitDie.die.sides)
    }
    val entry = CharacterBuild.LevelEntry(build.lastClass, answered, face)
    val after = when (val result = build.then(entry)) {
        is CharacterBuild.Result.Built -> result.build
        is CharacterBuild.Result.Refused -> error("${id.value} can't take $entry: ${result.findings}")
    }
    // A rolled level's die goes first, as a rest's does, its bonus the Constitution modifier the level ends with.
    val rolled = face?.let {
        val bonus = after.abilities[Ability.Constitution].modifier
        Occurrence.Own(DndEvent.DieRolled(id, DndEvent.DieRolled.What.HitDie, build.lastClass.hitDie.die.sides, it, bonus, it + bonus))
    }
    return listOfNotNull(
        rolled,
        Occurrence.Own(DndEvent.CharacterAdvanced(id, entry, hp + after.maxHp - build.maxHp)),
        Occurrence.Told(NarrativeEvent.LevelGained(id)),
    )
}

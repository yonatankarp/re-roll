package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.check.CheckResult
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame

/**
 * A rule system: the one seam between the engine and a game's rules. Each type parameter is the system's own class
 * for that part of the game, so a system is only ever handed what it made. A system with no frames, effects,
 * predicates or decisions passes `Nothing` there. A handler changes nothing: it is handed the run's state and the
 * dice to roll, and says what happened and what comes next.
 */
abstract class GameSystem<
    State : SystemState,
    AnyCheck : Check,
    AnyEncounter : Encounter,
    OwnFrame : SystemFrame,
    Effect : SystemEffect,
    Predicate : SystemPredicate,
    OwnEvent : SystemEvent,
    OwnResume : Resume<OwnFrame>,
    >(val definition: SystemDefinition) {
    abstract fun createRun(setup: RunSetup): State

    fun resolveCheck(asked: AnyCheck, state: State, dice: Dice): CheckResult<OwnEvent, OwnFrame, OwnResume> {
        val result = decideCheck(asked, state, dice)
        check(result.outcome in definition.outcomes.keys) {
            "System ${definition.id}: \"${result.outcome}\" is not one of its outcomes"
        }
        return result
    }

    protected abstract fun decideCheck(
        asked: AnyCheck,
        state: State,
        dice: Dice,
    ): CheckResult<OwnEvent, OwnFrame, OwnResume>

    /** [options] is what the adventure has planned for the ways [encounter] can end. */
    abstract fun startEncounter(
        encounter: AnyEncounter,
        options: Encounter.Options,
        state: State,
        dice: Dice,
    ): SystemResult<OwnEvent, OwnFrame, OwnResume>

    abstract fun runFrame(frame: OwnFrame, state: State, dice: Dice): SystemResult<OwnEvent, OwnFrame, OwnResume>

    abstract fun applyEffect(effect: Effect, state: State, dice: Dice): SystemResult<OwnEvent, OwnFrame, OwnResume>

    abstract fun holds(predicate: Predicate, state: State): Boolean

    /** The only place system state changes. The events every system shares are not the system's to fold. */
    abstract fun applyEvent(state: State, event: OwnEvent): State

    /**
     * The answer the system gives for an actor the player doesn't control. Only its own decisions reach it. An answer
     * that is none of the decision's options means the system is broken, and is refused for every caller.
     */
    fun policy(decision: Decision<OwnFrame, OwnResume>, state: State, dice: Dice): Option.Id {
        val answer = decidePolicy(decision, state, dice)
        check(decision.accepts(answer)) { "Policy chose unknown option \"$answer\" for ${decision.id}" }
        return answer
    }

    protected abstract fun decidePolicy(decision: Decision<OwnFrame, OwnResume>, state: State, dice: Dice): Option.Id

    /**
     * The answer the system's own tactics would give to its [decision] in [state], for a player who asks it to play
     * sensibly in their place, drawing on [dice] that are the asker's and never the run's; null where its tactics have
     * nothing to say, and for every decision of a system that has none.
     */
    open fun tactical(decision: Decision<OwnFrame, OwnResume>, state: State, dice: Dice): Option.Id? = null

    /** The decision the system is waiting on by its own rules, like whose turn it is. Null when it waits on none. */
    open fun nextDecision(state: State): Decision<OwnFrame, OwnResume>? = null

    /**
     * Whether [decision], left waiting by a save taken up at [state], is one the system could have asked there: a save
     * is read before its state is known, so only here can what it offers be checked against who is asked. Every
     * decision stands for a system with nothing to check.
     */
    open fun stands(decision: Decision<OwnFrame, OwnResume>, state: State): Boolean = true

    /**
     * The rests the party may take between a scene's choices in [state], in the order offered; none while resting is
     * not possible, as in a fight, and none for a system with no rests.
     */
    open fun rests(state: State): List<RestOption<Effect>> = emptyList()

    /**
     * What the player may do between a scene's choices in [state] besides choosing one, as from a character's sheet,
     * in the order offered; none for a system that offers nothing of the kind.
     */
    open fun sceneActions(state: State): List<SceneAction<Effect>> = emptyList()

    /**
     * What passing into another scene does by the system's rules, from [state] as it stood before the story entered
     * it; told after the story's own entry. None for a system for which the passing changes nothing.
     */
    open fun sceneEntered(state: State): List<OwnEvent> = emptyList()
}

package com.yonatankarp.reroll.run.state

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.scene.Scene

/**
 * A run of one [adventure] played under one rule [system], whose own classes every part of the run is typed by: the
 * adventure is written in the system's effects, predicates, checks and encounters.
 */
class Game<
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    >(
    internal val system: GameSystem<S, C, N, F, E, P, V, R>,
    internal val adventure: Adventure<E, P, C, N>,
) {
    /** What the player chooses as a run starts, in the order the system asks. */
    val settings: List<SystemSetting> get() = system.definition.settings

    /** The id of each scene of the adventure, in the order it lists them. */
    val sceneIds: List<Scene.Id> get() = adventure.sceneIds

    /** The pins of the adventure's map, each at the place of one of its scenes. */
    val pins: List<Adventure.Pin> get() = adventure.pins

    /**
     * Where the run stands once [happened] has. The only way a run changes. The system folds its own events; of
     * what it tells, the story keeps how an encounter ended, and the rest changes nothing.
     */
    fun apply(state: GameState<S, F, R, E>, happened: Happened<S, F, R, E, V>): GameState<S, F, R, E> =
        when (happened) {
            is Happened.OfRun -> when (val event = happened.event) {
                is RunEvent.RunStarted -> event.state
                is RunEvent.DiceRolled -> GameState(event.dice, state.stack, state.story, state.system)
                is RunEvent.FramePushed -> GameState(state.dice, state.stack + event.frame, state.story, state.system)
                is RunEvent.FramePopped -> GameState(state.dice, state.stack.dropLast(1), state.story, state.system)
            }
            is Happened.OfStory -> GameState(state.dice, state.stack, state.story.apply(happened.event), state.system)
            is Happened.OfSystem -> when (val occurrence = happened.occurrence) {
                is Occurrence.Own ->
                    GameState(state.dice, state.stack, state.story, system.applyEvent(state.system, occurrence.event))
                is Occurrence.Told -> when (val told = occurrence.event) {
                    is NarrativeEvent.EncounterEnded ->
                        GameState(state.dice, state.stack, state.story.apply(told), state.system)
                    is NarrativeEvent.ActorDefeated, is NarrativeEvent.ActorDowned, is NarrativeEvent.EncounterStarted,
                    NarrativeEvent.GmOpportunity, is NarrativeEvent.LevelGained, NarrativeEvent.PartyDefeated,
                    -> state
                }
            }
        }
}

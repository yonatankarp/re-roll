package com.yonatankarp.reroll.run.start

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.story.frame.opening

/**
 * How a run started from [seed] begins, with the options [chosen] for the rule system's settings. The world dice
 * draw the companions, then the rule system sets the run up with them, then the adventure's variants are rolled for:
 * what each rolled waits on top of entering the start scene, to run first. The play dice are left untouched for the
 * game itself. Each setting is played with the option chosen for it when that is one of its own, and its default
 * otherwise; a choice for a setting the system does not have is dropped.
 */
fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.opening(
    seed: Seed,
    chosen: Map<SystemSetting.Id, Option.Id>,
): RunEvent.RunStarted<S, F, R, E> {
    val world = SeededDice(RngState.fromSeed("$seed:world"))
    val party = listOf(RunSetup.Member(ActorId.PLAYER, PLAYER_NAME, RunSetup.Member.Role.Player)) +
        adventure.party.companions(world).map { (id, companion) ->
            RunSetup.Member(id, companion.name, RunSetup.Member.Role.Companion)
        }
    val settings = system.definition.settings.associate { it.id to it.resolve(chosen[it.id]) }
    val state = system.createRun(RunSetup(settings, party, world))
    // The frames are listed in the order they run, and the stack runs from its top, its last.
    val stack = adventure.opening(world).reversed().map { Stacked.Story(it) }
    return RunEvent.RunStarted(GameState(RngState.fromSeed("$seed:play"), stack, adventure.begin(), state))
}

// How the game names the player's character to a rule system.
private const val PLAYER_NAME = "You"

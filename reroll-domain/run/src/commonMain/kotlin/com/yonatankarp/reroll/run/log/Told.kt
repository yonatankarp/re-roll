package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.turn.sceneText
import com.yonatankarp.reroll.story.state.StoryEvent

/**
 * What the player is told while [events] happened, in the order they happened: the text of each scene they enter,
 * each as it reads the moment it is entered, so a scene's other texts see that visit and nothing after it, and one that
 * reads as nothing is not told; each clue the party found; and each thing the rule system said, with its state just
 * before it, so its words can still name whatever it took away. The
 * events are folded on from [before], where the run stood before them; with none, they must begin with the run's
 * start.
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
    > Game<S, C, N, F, E, P, V, R>.told(
    before: GameState<S, F, R, E>?,
    events: List<Happened<S, F, R, E, V>>,
): List<Telling<S, V>> {
    var now = before ?: requireNotNull(events.firstOrNull()?.started()) { "Events with no run before them start one" }
    return events.mapNotNull { happened ->
        val was = now
        now = apply(now, happened)
        when (happened) {
            is Happened.OfSystem -> Telling.Said(happened.occurrence, was.system)
            is Happened.OfRun, is Happened.OfStory -> happened.clue()?.let { Telling.Clue(it.text) }
                ?: if (happened.entersScene()) sceneText(now)?.ifEmpty { null }?.let { Telling.Scene(it) } else null
        }
    }
}

private fun Happened<*, *, *, *, *>.entersScene(): Boolean = when (this) {
    is Happened.OfStory -> when (event) {
        is StoryEvent.SceneEntered -> true
        is StoryEvent.FlagSet, is StoryEvent.ClockAdvanced, is StoryEvent.AttitudeAdjusted,
        is StoryEvent.ResourceAdjusted, is StoryEvent.SecretRevealed, is StoryEvent.ClueRevealed,
        is StoryEvent.BeatFired, is StoryEvent.CheckResolved, is StoryEvent.AdventureEnded, is StoryEvent.RestTaken,
        -> false
    }
    is Happened.OfRun, is Happened.OfSystem -> false
}

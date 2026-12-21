package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.system.SystemState

/** One thing the player is told of a run, in the order it happened. */
sealed interface Telling<out S : SystemState, out V : SystemEvent> {
    /** A scene the story entered, as its [text] read the moment it was entered. */
    data class Scene(val text: String) : Telling<Nothing, Nothing>

    /** A clue the party found, as its [text] reads. */
    data class Clue(val text: String) : Telling<Nothing, Nothing>

    /** What the rule system said happened, [occurrence], with its state as it stood just [before]. */
    data class Said<out S : SystemState, out V : SystemEvent>(val occurrence: Occurrence<V>, val before: S) : Telling<S, V>
}

package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.start.opening
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.Happened

/** A run opened from [seed] with the settings [start] chose, and settled to the first decision it waits on. */
fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.start(seed: Seed, start: Input.Start): Turn<S, F, R, E, V> {
    val opened = opening(seed, start.settings)
    return settle(opened.state, listOf(Happened.OfRun(opened)))
}

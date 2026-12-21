package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game

/** The save of the run of [adventure] from [seed] whose [log] this is, played under this game's rule system. */
fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.save(
    adventure: PluginId,
    seed: Seed,
    log: List<LogEntry<S, F, R, E, V>>,
): Save<S, F, R, E, V> = Save(Save.Header(system.definition.id, adventure, seed), log)

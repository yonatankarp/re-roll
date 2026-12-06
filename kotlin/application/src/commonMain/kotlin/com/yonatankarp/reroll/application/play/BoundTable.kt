package com.yonatankarp.reroll.application.play

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.log.LogEntry
import com.yonatankarp.reroll.run.log.told
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.start

/**
 * The table of [game], one rule system with one adventure, whose classes it is typed by; nothing it hands on is. The
 * start is logged with the settings as chosen, so playing it again chooses them again.
 */
class BoundTable<
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    >(private val game: Game<S, C, N, F, E, P, V, R>) : Table {
    override fun start(seed: Seed, settings: Map<SystemSetting.Id, Option.Id>): Session {
        val start = Input.Start(settings)
        val turn = game.start(seed, start)
        val log = listOf(LogEntry(start, turn.events))
        return BoundSession(game, seed, log, turn.state, turn.pending, game.told(null, turn.events))
    }
}

package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.Table
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.log.LogEntry
import com.yonatankarp.reroll.run.log.Resumption
import com.yonatankarp.reroll.run.log.resume
import com.yonatankarp.reroll.run.log.told
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.pending
import com.yonatankarp.reroll.run.turn.start

/**
 * The table of [game], the [adventure] it names under one rule system, whose classes it is typed by; nothing it hands
 * on is. Its runs are saved in [saves]. The start is logged with the settings as chosen, so playing it again chooses
 * them again.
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
    >(
    internal val adventure: PluginId,
    internal val game: Game<S, C, N, F, E, P, V, R>,
    internal val saves: SaveFormat<S, F, R, E, V>,
) : Table {
    override fun start(seed: Seed, settings: Map<SystemSetting.Id, Option.Id>): Session {
        val start = Input.Start(settings)
        val turn = game.start(seed, start)
        val log = listOf(LogEntry(start, turn.events))
        return BoundSession(this, seed, log, turn.state, turn.pending, game.told(null, turn.events))
    }

    /**
     * A save of another adventure is refused without being taken up, since its log is of scenes this one need not
     * have. A run taken up again has told nothing yet.
     */
    override fun load(text: SavedText): Loaded {
        val save = when (val read = saves.read(text)) {
            is SaveFormat.Read.Saved -> read.save
            is SaveFormat.Read.Unreadable -> return Loaded.Refused(listOf(Loaded.Finding.Unreadable(read.flaw)))
        }
        if (save.header.adventure != adventure) {
            return Loaded.Refused(listOf(Loaded.Finding.AnotherAdventure(save.header.adventure, adventure)))
        }
        return when (val resumption = game.resume(save)) {
            is Resumption.Resumed -> Loaded.Playing(
                BoundSession(
                    this, save.header.seed, save.log, resumption.state, game.pending(resumption.state), emptyList(),
                ),
            )
            is Resumption.Refused -> Loaded.Refused(resumption.findings.map(Loaded.Finding::Unresumable))
        }
    }
}

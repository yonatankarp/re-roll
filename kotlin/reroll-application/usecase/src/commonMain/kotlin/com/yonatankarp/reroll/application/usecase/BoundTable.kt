package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.Table
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.output.PluginStamp
import com.yonatankarp.reroll.application.port.output.Presentation
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.log.LogEntry
import com.yonatankarp.reroll.run.log.Resumption
import com.yonatankarp.reroll.run.log.Telling
import com.yonatankarp.reroll.run.log.resume
import com.yonatankarp.reroll.run.log.told
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.pending
import com.yonatankarp.reroll.run.turn.start
import com.yonatankarp.reroll.story.adventure.Adventure

/**
 * The table of [game], the [adventure] it names under one rule system, whose classes it is typed by; nothing it hands
 * on is. Its runs are saved in [saves] and shown through the system's [view], its scenes with the titles and
 * paintings of its [presentation]. The start is logged with the settings as chosen, so playing it again chooses them
 * again. Its [tactics] are the system the game is played under, asked what it would answer; a table set out from a
 * game alone has none and suggests nothing. Its [plugins] are those it is played with, recorded in each save made at it,
 * and held against those a save records when it is loaded. Its [credits] are those the content it is played with asks to
 * be given, shown by each of its sessions.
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
    > private constructor(
    internal val adventure: PluginId,
    internal val game: Game<S, C, N, F, E, P, V, R>,
    internal val saves: SaveFormat<S, F, R, E, V>,
    internal val view: SystemView<S, F, R, V>,
    internal val presentation: Presentation,
    internal val tactics: GameSystem<S, C, N, F, E, P, V, R>?,
    internal val plugins: List<PluginStamp>,
    internal val credits: List<String>,
) : Table {
    constructor(
        adventure: PluginId,
        game: Game<S, C, N, F, E, P, V, R>,
        saves: SaveFormat<S, F, R, E, V>,
        view: SystemView<S, F, R, V>,
        presentation: Presentation,
        plugins: List<PluginStamp> = emptyList(),
        credits: List<String> = emptyList(),
    ) : this(adventure, game, saves, view, presentation, null, plugins.toList(), credits.toList())

    /** The table of [played] under [system], whose tactics it asks of the decisions the system waits on. */
    constructor(
        adventure: PluginId,
        system: GameSystem<S, C, N, F, E, P, V, R>,
        played: Adventure<E, P, C, N>,
        saves: SaveFormat<S, F, R, E, V>,
        view: SystemView<S, F, R, V>,
        presentation: Presentation,
        plugins: List<PluginStamp> = emptyList(),
        credits: List<String> = emptyList(),
    ) : this(adventure, Game(system, played), saves, view, presentation, system, plugins.toList(), credits.toList())

    override val settings: List<SystemSetting> get() = game.settings

    override fun start(seed: Seed, settings: Map<SystemSetting.Id, Option.Id>): Session {
        val start = Input.Start(settings)
        val turn = game.start(seed, start)
        val log = listOf(LogEntry(start, turn.events))
        return BoundSession(this, seed, log, turn.state, turn.pending, game.told(null, turn.events))
    }

    /**
     * A save of another adventure is refused without being taken up, since its log is of scenes this one need not
     * have, and so is one played with a plugin this table is not played with, for the first such plugin it records.
     * A plugin whose fingerprint differs from the one recorded is told, and the run is taken up under it as it is
     * now. A run taken up again has told nothing yet.
     */
    override fun load(text: SavedText): Loaded {
        val read = when (val read = saves.read(text)) {
            is SaveFormat.Read.Saved -> read
            is SaveFormat.Read.Unreadable -> return Loaded.Refused(listOf(Loaded.Finding.Unreadable(read.flaw)))
        }
        val save = read.save
        if (save.header.adventure != adventure) {
            return Loaded.Refused(listOf(Loaded.Finding.AnotherAdventure(save.header.adventure, adventure)))
        }
        val now = plugins.associate { it.plugin to it.fingerprint }
        read.plugins.firstOrNull { it.plugin !in now }?.let { return Loaded.Refused(listOf(Loaded.Finding.MissingPlugin(it.plugin))) }
        val changed = read.plugins.filter { now[it.plugin] != it.fingerprint }.map { Loaded.Changed(it.plugin) }.distinct()
        return when (val resumption = game.resume(save)) {
            is Resumption.Resumed -> Loaded.Playing(
                BoundSession(
                    this, save.header.seed, save.log, resumption.state, game.pending(resumption.state), emptyList(),
                ),
                changed,
            )
            is Resumption.Refused -> Loaded.Refused(resumption.findings.map(Loaded.Finding::Unresumable))
        }
    }

    /**
     * What [tellings] tell, a line each: each scene as it read, and each clue found and what the system said in its
     * view's words, if any, the latter with its picture and the round of the fight it was said in.
     */
    internal fun lines(tellings: List<Telling<S, V>>): List<Line> = tellings.mapNotNull { telling ->
        when (telling) {
            is Telling.Scene -> Line(Line.Kind.Scene, telling.text)
            is Telling.Clue -> view.clue(telling.text)?.let { Line(Line.Kind.Event, it) }
            is Telling.Said -> view.line(telling.occurrence, telling.before)?.let {
                Line(Line.Kind.Event, it, view.icon(telling.occurrence, telling.before), view.round(telling.before))
            }
        }
    }

    /**
     * What the system said of its own in [tellings] that rolled dice, a roll each in its view's words with the round of
     * the fight it was rolled in; scenes, clues and shared events roll nothing.
     */
    internal fun rolls(tellings: List<Telling<S, V>>): List<Roll> = tellings.mapNotNull { telling ->
        when (telling) {
            is Telling.Scene, is Telling.Clue -> null
            is Telling.Said -> when (val occurrence = telling.occurrence) {
                is Occurrence.Told -> null
                is Occurrence.Own -> view.roll(occurrence.event, telling.before)?.copy(round = view.round(telling.before))
            }
        }
    }

    /**
     * What the system said in [tellings], of its own or shared, that the board plays out, a cue each in its view's words;
     * scenes and clues play nothing.
     */
    internal fun cues(tellings: List<Telling<S, V>>): List<Cue> = tellings.mapNotNull { telling ->
        when (telling) {
            is Telling.Scene, is Telling.Clue -> null
            is Telling.Said -> view.cue(telling.occurrence, telling.before)
        }
    }
}

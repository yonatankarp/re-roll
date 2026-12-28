package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.library.BookSection
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.play.AdventureMap
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.ChapterArt
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.Trial
import com.yonatankarp.reroll.application.port.input.play.Undone
import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.port.input.shown.Lead
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Rest
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.input.shown.Shop
import com.yonatankarp.reroll.application.port.input.sound.Ambience
import com.yonatankarp.reroll.application.port.input.sound.SoundPath
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.log.LogEntry
import com.yonatankarp.reroll.run.log.Telling
import com.yonatankarp.reroll.run.log.clues
import com.yonatankarp.reroll.run.log.fold
import com.yonatankarp.reroll.run.log.replay
import com.yonatankarp.reroll.run.log.save
import com.yonatankarp.reroll.run.log.told
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.Pending
import com.yonatankarp.reroll.run.turn.Step
import com.yonatankarp.reroll.run.turn.endsForCertain
import com.yonatankarp.reroll.run.turn.pending
import com.yonatankarp.reroll.run.turn.sceneText
import com.yonatankarp.reroll.run.turn.step
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.state.EndReason
import com.yonatankarp.reroll.run.log.Replayed as PlayedAgain

/**
 * A session at [table], typed by its classes: the [log] of what the player put in with what each brought about, the
 * [state] the run stands at, the decision [waiting] there, and what the last input told ([tellings]). Only its table and
 * itself make one, each from a run as it was played or taken up again from its save, so its parts always agree. No
 * list it is handed is copied: each is made for it, or is the log a save already keeps as its own. What the rule
 * system shows of it is asked of the table's view as it is read; what takes the whole log, or trying the choices, is
 * worked out at its first read and kept, never changing since the session does not.
 */
@ConsistentCopyVisibility
internal data class BoundSession<
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > internal constructor(
    private val table: BoundTable<S, C, N, F, E, P, V, R>,
    override val seed: Seed,
    private val log: List<LogEntry<S, F, R, E, V>>,
    private val state: GameState<S, F, R, E>,
    private val waiting: Pending<F, R>?,
    private val tellings: List<Telling<S, V>>,
) : Session {
    private val game: Game<S, C, N, F, E, P, V, R> get() = table.game

    override val adventure: PluginId get() = table.adventure

    override val inputs: List<Input> get() = log.map { it.input }

    override val pending: Decision<*, *>? get() = waiting.decision

    override val ended: EndReason? get() = state.story.ended

    override val scene: String? get() = game.sceneText(state)

    override val standsIn: Scene.Id? get() = state.story.scene

    override val visited: Set<Scene.Id> get() = state.story.visits.keys

    override val scenes: List<Scene.Id> get() = game.sceneIds

    override val map: AdventureMap?
        get() = table.presentation.map?.let { picture ->
            AdventureMap(picture, game.pins.map { AdventureMap.Pin(it.scene, table.presentation.title(it.scene), it.scene in visited, it.x, it.y) })
        }

    override val lines: List<Line> by lazy { table.lines(tellings) }

    override val cues: List<Cue> by lazy { table.cues(tellings) }

    override val told: List<String> get() = lines.filter { it.kind == Line.Kind.Scene }.map { it.text }

    // shortcut: the whole log is told again once for each session, so an answer costs more as the run grows, which is
    // why it is read off the thread that draws; carry it on from the session before if a long campaign shows it.
    override val story: List<Line> by lazy { table.lines(game.told(null, log.flatMap { it.events })) }

    // shortcut: the whole log's clues are gathered again once for each session, as the story is; carry the leads on
    // from the session before if a long campaign shows it.
    override val leads: List<Lead> by lazy {
        log.flatMapIndexed { step, entry -> entry.clues.map { it.secret to Lead.Clue(it.text, step) } }
            .asReversed()
            .groupBy({ it.first }, { it.second })
            .values
            .map { Lead(it) }
    }

    override val choices: List<ChoiceGroup>
        get() = shown().mapNotNull { group ->
            group.choices.filter { it.option !in apart }.takeIf { it.isNotEmpty() }?.let { ChoiceGroup(group.title, it, group.note) }
        }

    override val rests: List<ChoiceGroup.Choice>
        get() = when (waiting) {
            is Pending.OfStory -> shown().flatMap { it.choices }.filter { it.option in waiting.rests }
            is Pending.OfSystem, null -> emptyList()
        }

    override val camp: Map<Option.Id, Rest>
        get() = rests.mapNotNull { rest -> table.view.rest(rest.option, state.system)?.let { rest.option to it } }.toMap()

    override val actions: Set<Option.Id>
        get() = when (waiting) {
            is Pending.OfStory -> waiting.actions
            is Pending.OfSystem, null -> emptySet()
        }

    /** The options of the decision waited on as the rule system shows them, the scene's rests and actions among them. */
    private fun shown(): List<ChoiceGroup> = waiting?.let { table.view.choices(it, state.system) }.orEmpty()

    /** The scene's options drawn apart from its choices: its rests and its actions. */
    private val apart: Set<Option.Id>
        get() = when (waiting) {
            is Pending.OfStory -> waiting.rests + waiting.actions
            is Pending.OfSystem, null -> emptySet()
        }

    override val party: List<Sheet> get() = table.view.party(state.system).map { it.answering(pending) }

    override val card: Card?
        get() = waiting?.let { pending ->
            table.view.card(pending, state.system) ?: table.view.moment(tellings.said(), pending, state.system)
        }

    override val shop: Shop? get() = waiting?.let { table.view.shop(it, state.system) }

    override val creation: Creation? get() = waiting?.let { table.view.creation(it, state.system) }

    override val combat: Combat? get() = waiting?.let { table.view.combat(it, state.system) }

    // shortcut: the whole log is walked again once for each session, as the story is; carry the rolls on from the
    // session before if a long campaign shows it.
    override val rolls: List<List<Roll>> by lazy {
        var before: GameState<S, F, R, E>? = null
        log.map { entry ->
            table.rolls(game.told(before, entry.events)).also {
                before = before?.let { entry.events.fold(it, game::apply) } ?: game.fold(listOf(entry))
            }
        }
    }

    override val playerDied: Boolean get() = table.view.playerDied(state.system)

    // Tried among the choices as drawn: when every one would end the adventure, there is nothing to warn of. Only the
    // scene's own decision can end it, so the system's are never tried.
    override val endsEarly: Set<Option.Id> by lazy {
        when (waiting) {
            is Pending.OfStory -> {
                val offered = choices.flatMap { group -> group.choices.map { it.option } }
                val ending = offered.filter { game.endsForCertain(state, Input.Answer(waiting.decision.id, it)) }
                if (ending.size < offered.size) ending.toSet() else emptySet()
            }
            is Pending.OfSystem, null -> emptySet()
        }
    }

    // `step` gives a new state and leaves this one, its dice among it, as it was, so a trial leaves no trace.
    override fun tried(option: Option.Id): Trial? = when (waiting) {
        is Pending.OfStory -> when (val step = game.step(state, Input.Answer(waiting.decision.id, option))) {
            is Step.Taken -> if (step.turn.state.story.ended == null) Trial.GoesOn else Trial.Ends
            is Step.Refused -> Trial.Rejected
        }
        is Pending.OfSystem, null -> null
    }

    override val ending: String?
        get() = state.story.scene?.takeIf { ended == EndReason.Ending }?.let(table.presentation::title)

    override val credits: List<String> get() = table.credits

    // shortcut: the whole log is told again once for each session, as the story is; carry the tally on from the
    // session before if a long campaign shows it.
    override val tally: List<String> by lazy {
        table.view.tally(game.told(null, log.flatMap { it.events }).said())
    }

    override val picture: PicturePath? get() = state.story.scene?.let(table.presentation::picture)

    override val chapter: ChapterArt?
        get() = state.story.scene?.let { scene -> table.presentation.chapterPicture(scene)?.let { ChapterArt("$adventure:$scene", it) } }

    override val sceneTitle: String? get() = state.story.scene?.let(table.presentation::title)

    override val sections: List<BookSection> get() = state.story.scene?.let(table.presentation::sections).orEmpty()

    override val ambience: Ambience get() = standsIn?.let { table.presentation.ambience(it, scene.orEmpty()) } ?: Ambience.None

    override val reading: SoundPath? get() = scene?.let(table.presentation::reading)

    override fun answer(option: Option.Id): Answered {
        val decision = pending ?: return Answered.Refused(Step.Refused.NothingWaiting)
        val answer = Input.Answer(decision.id, option)
        return when (val step = game.step(state, answer)) {
            is Step.Taken -> Answered.Next(
                BoundSession(
                    table, seed, log + LogEntry(answer, step.turn.events), step.turn.state, step.turn.pending,
                    game.told(state, step.turn.events),
                ),
            )
            is Step.Refused -> Answered.Refused(step)
        }
    }

    override val undoable: Boolean get() = log.size > 1 && (forgiven || goneBackOver)
    override val unforgiving: Boolean get() = !forgiven

    /** Whether the run started with a forgiving option for one of the system's settings, its default where none was chosen. */
    private val forgiven: Boolean
        get() = when (val start = log.first().input) {
            is Input.Start -> game.settings.any { it.forgives(start.settings[it.id]) }
            is Input.Answer -> false
        }

    /** Whether the decision waiting now, and the one the last answer answered, are both steps to go back over. */
    private val goneBackOver: Boolean
        get() = waiting.decision?.revisable == true &&
            game.fold(log.dropLast(1))?.let { game.pending(it).decision?.revisable } == true

    // The log told again without its last entry, so the dice stand where they stood and the same answer rolls the same.
    override fun undone(): Undone {
        if (log.size < 2) return Undone.Refused(Undone.Reason.NothingToUndo)
        if (!undoable) return Undone.Refused(Undone.Reason.NotAllowed)
        val kept = log.dropLast(1)
        val state = checkNotNull(game.fold(kept)) { "A session's log begins with its start" }
        return Undone.Back(
            BoundSession(table, seed, kept, state, game.pending(state), game.told(game.fold(kept.dropLast(1)), kept.last().events)),
        )
    }

    // A scene's choice is the story's, so only the system's own decisions get a suggestion. A Refusal is the rules'
    // word that a damaged save asks what cannot be played: no suggestion, as answering it is refused. Anything else escapes.
    override fun suggested(dice: Dice): Option.Id? = when (waiting) {
        is Pending.OfSystem -> try {
            table.tactics?.tactical(waiting.decision, state.system, dice)
        } catch (refused: Refusal) {
            null
        }
        is Pending.OfStory, null -> null
    }

    // A session's inputs begin with its one start, so a replay of them holds at least that. It is the same run when its
    // log is, which is all its save holds of it beside its seed: what the last input told is the session's, not the run's.
    override fun replayed(): Replayed = when (val replay = game.replay(seed, inputs)) {
        is PlayedAgain.Played -> {
            val again = BoundSession(
                table, seed, replay.log, replay.state, game.pending(replay.state),
                game.told(game.fold(replay.log.dropLast(1)), replay.log.last().events),
            )
            Replayed.Again(again, replay.log == log)
        }
        is PlayedAgain.Refused -> Replayed.Refused(replay.reason)
    }

    override fun saved(): SavedText = table.saves.write(game.save(adventure, seed, log), table.plugins)
}

/** The decision this waits on, none when nothing is waited on. */
private val Pending<*, *>?.decision: Decision<*, *>?
    get() = when (this) {
        null -> null
        is Pending.OfStory -> decision
        is Pending.OfSystem -> decision
    }

/** What the rule system said among these tellings, in order, without the scenes entered and the clues found. */
private fun <S : SystemState, V : SystemEvent> List<Telling<S, V>>.said(): List<Telling.Said<S, V>> = mapNotNull { telling ->
    when (telling) {
        is Telling.Scene, is Telling.Clue -> null
        is Telling.Said -> telling
    }
}

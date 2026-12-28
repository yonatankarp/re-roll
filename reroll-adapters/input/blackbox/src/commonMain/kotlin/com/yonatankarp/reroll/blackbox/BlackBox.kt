package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.DeleteSave
import com.yonatankarp.reroll.application.port.input.save.Deleted
import com.yonatankarp.reroll.application.port.input.save.ListSaves
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.application.port.input.save.LoadRun
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.SaveRun
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.start.Seed

/**
 * The game as a black-box case plays it: each command is played through the application's use cases, and what the
 * player can then observe is shown. A run is started from the seed the case names by the [StartRun] that [startRun]
 * gives for that seed; answers go through [answerDecision], saves through [saveRun] and [loadRun], and are listed and
 * deleted through [listSaves] and [deleteSave]. As the game keeps a run while it is played, the start and the
 * answer use cases it is given keep each start and each answer under its autosave, never a save taken up, and an
 * autosave that fails leaves the run playing. It holds
 * the run it plays, as a player at the screen does, so a case's commands are played one after another, its start
 * first.
 */
class BlackBox(
    private val startRun: (Seed) -> StartRun,
    private val answerDecision: AnswerDecision,
    private val saveRun: SaveRun,
    private val loadRun: LoadRun,
    private val listSaves: ListSaves,
    private val deleteSave: DeleteSave,
) {
    /** The run being played and the start it came from, which a restart starts again; none before a start. */
    private var playing: Playing? = null

    /** What [command] does to the run being played. */
    fun play(command: Command): Played {
        val now = playing
        return when (command) {
            is Command.Start -> start(command, command.seed)
            is Command.Restart -> now?.let { start(it.start, command.seed) }
            is Command.Choose -> now?.choose(command.pick)
            is Command.Act -> now?.act(command.ids)
            is Command.Save -> now?.save(command.name)
            is Command.Load -> now?.load(command.name)
            Command.ListSaves -> now?.listed()
            is Command.Delete -> now?.delete(command.name)
        } ?: Played.Stopped("No run has been started")
    }

    private fun start(start: Command.Start, seed: String): Played {
        val parsed = Seed.parse(seed) ?: return Played.Stopped("A seed needs at least one character")
        return when (val started = startRun(parsed)(start.adventure, start.settings.chosen())) {
            is Started.Playing -> Playing(start, started.session).taken(started.session.lines)
            is Started.Refused -> Played.Stopped(started.issues.joinToString("\n"))
        }
    }

    private fun Playing.choose(pick: Pick): Played {
        val options = session.shownOptions()
        val named = when (pick) {
            is Pick.Place -> options.filterIndexed { index, _ -> index + 1.0 == pick.number }
            is Pick.Text -> options.filter { it.id.value == pick.text }.ifEmpty {
                val label = pick.text.trimmedAsWritten().lowercase()
                options.filter { it.label.lowercase() == label }
            }
        }
        return when (named.size) {
            0 -> refused(Refusal.NotAChoice)
            1 -> when (val answered = answerDecision(session, named.single().id)) {
                is Answered.Next -> Playing(start, answered.session).taken(answered.session.lines)
                is Answered.Refused -> Played.Stopped(answered.reason.said)
            }
            else -> refused(Refusal.Ambiguous)
        }
    }

    // Each id is answered in turn while it is on screen; one that is not keeps the answers before it, and what they told.
    private fun Playing.act(ids: List<String>): Played {
        var now = this
        val told = mutableListOf<Line>()
        for (id in ids) {
            val option = now.session.pending?.options.orEmpty().find { it.id.value == id }
                ?: return now.taken(told, Refusal.NotAChoice)
            now = when (val answered = answerDecision(now.session, option.id)) {
                is Answered.Next -> Playing(start, answered.session)
                is Answered.Refused -> return Played.Stopped(answered.reason.said).also { playing = now }
            }
            told += now.session.lines
        }
        return now.taken(told)
    }

    private fun Playing.save(name: String): Played = when (val saved = saveRun(session, name)) {
        Saved.Kept -> taken(emptyList())
        Saved.NameTooLong -> Played.Stopped("The name $name is longer than the saves can keep")
        is Saved.NotKept -> Played.Stopped(saved.said)
    }

    /**
     * The save [name] of [adventure] taken up with no run played before it, as a game just opened takes one up: no run
     * is kept first, so no autosave is written over or thrown away. A restart starts [adventure] again with [settings].
     * One not there starts nothing.
     */
    fun resume(adventure: PluginId, name: String, settings: Map<String, String>): Played =
        restore(SaveName(adventure, name), { Command.Start(adventure, it.seed.toString(), settings) }) {
            Played.Stopped("There is no save $name")
        }

    private fun Playing.load(name: String): Played = restore(SaveName(session.adventure, name), { start }) { refused(Refusal.NoSuchSave) }

    private fun restore(name: SaveName, start: (Session) -> Command.Start, missing: () -> Played): Played = when (val restored = loadRun(name)) {
        is Restored.Playing -> Playing(start(restored.session), restored.session).taken(restored.session.lines)
        Restored.NoSuchSave -> missing()
        is Restored.NotRead -> Played.Stopped(restored.said)
        is Restored.Unplayable -> Played.Stopped(restored.issues.joinToString("\n"))
        is Restored.Refused -> Played.Stopped(restored.findings.joinToString("\n") { it.said })
    }

    // Every save kept, the run's own adventure's by the names the player gave them; a save that shows no card, or no
    // count of its steps, cannot be listed so.
    private fun Playing.listed(): Played {
        val saves = listSaves().map { save ->
            when (save) {
                is ListedSave.Kept -> {
                    val card = save.card
                    val steps = card?.steps ?: return Played.Stopped("The save ${save.name.name} of ${save.name.adventure} shows no card to list it by")
                    val named = card.kind == SaveCard.Kind.Manual && save.name.adventure == session.adventure
                    KeptSave(card.kind, save.name.name.takeIf { named }, save.name.adventure, steps, card.ended)
                }
                is ListedSave.Damaged -> return Played.Stopped("The save ${save.name.name} of ${save.name.adventure} is damaged: ${save.said}")
            }
        }
        playing = this
        return Played.Shown(session.screen(emptyList()), null, saves.sortedBy { it.json().toString() })
    }

    // A save is looked for among those kept, damaged ones too, before it is deleted: one not there is refused.
    private fun Playing.delete(name: String): Played {
        val saved = SaveName(session.adventure, name)
        if (listSaves().none { it.name == saved }) return refused(Refusal.NoSuchSave)
        return when (val deleted = deleteSave(saved)) {
            Deleted.Gone -> taken(emptyList())
            is Deleted.NotDeleted -> Played.Stopped(deleted.said)
        }
    }

    // The run goes on from here, and shows what it told since the command before; a refusal tells nothing new.
    private fun Playing.taken(told: List<Line>, refused: Refusal? = null): Played {
        playing = this
        return Played.Shown(session.screen(told), refused)
    }

    private fun Playing.refused(refusal: Refusal): Played = taken(emptyList(), refusal)

    /** A run being played, [session], and the [start] it came from. */
    private class Playing(val start: Command.Start, val session: Session)
}

/**
 * What this session shows, having told [told] since the command before: of its choices and its rests, only the small
 * print of those that have some; of its card, its title, lines and footer; and of its fight, the turn order, each
 * fighter dying told so apart from its words, as the session tells no other way of being down.
 */
private fun Session.screen(told: List<Line>): Screen = Screen(
    scene, told.filter { it.kind == Line.Kind.Scene }.map { it.text }, pending?.id, pending?.actor, pending?.prompt,
    shownOptions(), ended,
    told,
    (choices.flatMap { it.choices } + rests).mapNotNull { choice -> choice.detail?.let { choice.option to it } }.toMap(),
    party,
    playerDied,
    endsEarly,
    ending,
    card?.let { Screen.Card(it.title, it.lines, it.footer) },
    combat?.let { fight ->
        Screen.Fight(
            fight.title,
            fight.fighters.map { Screen.Combatant(it.name, it.side, it.acting, it.details, if (it.dying) Screen.Status.Dying else null) },
        )
    },
)

/**
 * The options of the decision waited on, in the order offered, each under the words the rule system draws it in where
 * it draws one (among the choices, the rests or the scene's actions), else under its own label.
 */
private fun Session.shownOptions(): List<Option> {
    val drawn = (choices.flatMap { it.choices } + rests + actions).associate { it.option to it.label }
    return pending?.options.orEmpty().map { option -> drawn[option.id]?.let { option.copy(label = it) } ?: option }
}

/** The options chosen for the rule system's settings, a setting or a choice left blank read as none chosen. */
private fun Map<String, String>.chosen(): Map<SystemSetting.Id, Option.Id> =
    filter { (setting, option) -> setting.isNotBlank() && option.isNotBlank() }
        .map { (setting, option) -> SystemSetting.Id(setting) to Option.Id(option) }
        .toMap()

/** The text without the white space and line ends around it, as a player's words are read when naming a choice. */
private fun String.trimmedAsWritten(): String =
    trim { it in LINE_ENDS_AND_SPACES || it.category == CharCategory.SPACE_SEPARATOR }

/** What is dropped around a label's words, beside every space separator. */
private const val LINE_ENDS_AND_SPACES = "\t\n\u000B\u000C\r\u2028\u2029\uFEFF"

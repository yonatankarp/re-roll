package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.LoadRun
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.SaveRun
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.start.Seed

/**
 * The game as a black-box case plays it: each command is played through the application's use cases, and what the
 * player can then observe is shown. A run is started from the seed the case names by the [StartRun] that [startRun]
 * gives for that seed; answers go through [answerDecision], saves through [saveRun] and [loadRun]. It holds the run
 * it plays, as a player at the screen does, so a case's commands are played one after another, its start first.
 */
class BlackBox(
    private val startRun: (Seed) -> StartRun,
    private val answerDecision: AnswerDecision,
    private val saveRun: SaveRun,
    private val loadRun: LoadRun,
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
            Command.ListSaves, is Command.Delete -> Played.Owed(command)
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
        val options = session.pending?.options.orEmpty()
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

    private fun Playing.load(name: String): Played = when (val restored = loadRun(SaveName(session.adventure, name))) {
        is Restored.Playing -> Playing(start, restored.session).taken(restored.session.lines)
        Restored.NoSuchSave -> refused(Refusal.NoSuchSave)
        is Restored.NotRead -> Played.Stopped(restored.said)
        is Restored.Unplayable -> Played.Stopped(restored.issues.joinToString("\n"))
        is Restored.Refused -> Played.Stopped(restored.findings.joinToString("\n") { it.said })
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
 * print of those that have some.
 */
private fun Session.screen(told: List<Line>): Screen = Screen(
    scene, told.filter { it.kind == Line.Kind.Scene }.map { it.text }, pending?.id, pending?.actor, pending?.prompt,
    pending?.options.orEmpty(), ended,
    told,
    (choices.flatMap { it.choices } + rests).mapNotNull { choice -> choice.detail?.let { choice.option to it } }.toMap(),
    party,
    playerDied,
    endsEarly,
    ending,
)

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

package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.Clock
import kotlin.time.Instant

/** The version each line of a script's output is written under: the black-box contract its screens follow. */
private const val VERSION = "blackbox/1"

/** The options the command line takes, each written `--<name>=<value>`. */
private val OPTIONS = listOf("seed", "difficulty", "saves", "script", "load")

/** Screens written out for a reader, one field a line. */
private val pretty = Json { prettyPrint = true }

/**
 * The game played with no window, `<adventure> [--seed=<seed>] [--difficulty=<option>] [--saves=<folder>]
 * [--script=<file>|-]`, through the [BlackBox] that [blackBox] gives over the saves folder named, or its own when none
 * is. With no adventure it lists those [listAdventures] lists and how it is called. A run starts from the seed named,
 * or one [randomSeed] gives when none is; `--load=<name>` takes up the adventure's save of that name instead, a
 * run's autosave by `<seed>-autosave`. A save left unnamed in words is named by the time [now] gives.
 *
 * Without `--script` it is played in words: each line a number or label naming a choice on screen, or `act <ids…>`,
 * `save [name]` (the time when none), `saves`, `load <name>`, `delete <name>`, `restart [seed]`, `json` for the screen as JSON, or `quit`.
 * With it, the commands are JSON, a list of them in the file [readScript] reads or one a line from the input under
 * `-`, and each command's screen is written as one JSON line: the contract's version, the step, the command as
 * written, a listing's saves or a restart's seed as its result, and the screen; or, for a command refused or not read,
 * what was wrong in place of the result. A file stops at the first; the input plays on.
 */
class PlayCommandLine(
    private val listAdventures: ListAdventures,
    private val blackBox: (saves: String?) -> BlackBox,
    private val randomSeed: () -> String,
    private val readScript: (path: String) -> String,
    private val now: () -> Instant = { Clock.System.now() },
) {
    /**
     * Plays as [args] ask, reading the player's lines from [input], writing what the game shows to [write] as it
     * comes and what refuses the arguments to [err]. Gives the exit code: 0 when every command was taken, 1 when the
     * run could not start or a script's command was refused or not read, 2 when the arguments are refused.
     */
    fun run(args: List<String>, input: Sequence<String>, write: (String) -> Unit, err: (String) -> Unit): Int {
        val (flags, words) = args.partition { it.startsWith("--") }
        val written = flags.associate { it.substringBefore('=').removePrefix("--") to it.substringAfter('=', "") }
        (flags.firstOrNull { '=' !in it || it.substringBefore('=').removePrefix("--") !in OPTIONS })?.let { flag ->
            err("Unknown option $flag")
            return 2
        }
        val adventure = words.firstOrNull()
        if (adventure == null) {
            listAdventures().forEach { write("${it.id}  ${it.title}\n") }
            write("Usage: play <adventure> [--seed=<seed>] [--difficulty=<option>] [--saves=<folder>] [--script=<file>|-]\n")
            write("       play <adventure> --load=<name> [--saves=<folder>] [--script=<file>|-]\n")
            return 0
        }
        val seed = written["seed"]?.ifEmpty { null } ?: randomSeed()
        val settings = written["difficulty"]?.ifEmpty { null }?.let { mapOf("difficulty" to it) }.orEmpty()
        val start = linkedMapOf<String, JsonElement>("adventure" to JsonPrimitive(adventure), "seed" to JsonPrimitive(seed))
        if (settings.isNotEmpty()) start["settings"] = JsonObject(settings.mapValues { (_, option) -> JsonPrimitive(option) })
        val resume = written["load"]
        val opening = if (resume == null) JsonObject(mapOf("start" to JsonObject(start))) else JsonObject(mapOf("load" to JsonPrimitive(resume)))
        val box = blackBox(written["saves"])
        val id = PluginId.parse(adventure)
        // A save is taken up from a run of its adventure, started on a seed of its own so no autosave it may be is written over.
        // shortcut: that run keeps an autosave of its own, which counts among those kept; load without a run if one ever can be.
        val started = if (id == null) {
            Played.Stopped("Not a plugin id: $adventure")
        } else {
            box.play(Command.Start(id, if (resume == null) seed else randomSeed(), settings)).let { first ->
                if (resume == null || first !is Played.Shown) first else box.play(Command.Load(resume)).refusedAsStopped(Command.Load(resume))
            }
        }
        val script = written["script"]
        val screen = when (started) {
            is Played.Shown -> started.screen
            is Played.Stopped -> {
                if (script == null) err(started.said) else write(envelope(0, opening, error = started.said, screen = null))
                return 1
            }
        }
        return if (script == null) words(box, seed, resume, screen, input, write) else Script(box, screen, write).play(opening, script, input)
    }

    /** A script being played: its steps written one a line, the last screen shown, and whether a command failed. */
    private inner class Script(private val box: BlackBox, private var last: Screen, private val write: (String) -> Unit) {
        private var step = 0
        private var failed = false

        fun play(opening: JsonElement, script: String, input: Sequence<String>): Int {
            write(envelope(step, opening, screen = last))
            if (script == "-") {
                input.filter { it.isNotBlank() }.forEach { perform(it) }
            } else {
                val commands = try {
                    Json.parseToJsonElement(readScript(script))
                } catch (unread: SerializationException) {
                    write(envelope(1, JsonPrimitive(script), error = unread.message.orEmpty(), screen = last))
                    return 1
                }
                if (commands !is JsonArray) {
                    write(envelope(1, commands, error = "A script is a list of commands", screen = last))
                    return 1
                }
                for (command in commands) if (!perform(command)) return 1
            }
            return if (failed) 1 else 0
        }

        private fun perform(line: String): Boolean {
            val json = try {
                Json.parseToJsonElement(line)
            } catch (unread: SerializationException) {
                step += 1
                return failed(JsonPrimitive(line), unread.message.orEmpty(), last)
            }
            return perform(json)
        }

        // Each command is one step; one refused or not read is written with the screen as it now stands.
        private fun perform(json: JsonElement): Boolean {
            step += 1
            val command = try {
                commandOf(json, randomSeed)
            } catch (refused: IllegalArgumentException) {
                return failed(json, refused.message.orEmpty(), last)
            }
            if (command is Command.Start) return failed(json, "A run is started from the command line, not by a script", last)
            return when (val played = box.play(command)) {
                is Played.Shown -> {
                    last = played.screen
                    val refusal = played.refused
                    if (refusal != null) {
                        failed(json, refusal.said(command), played.screen)
                    } else {
                        write(envelope(step, json, result = played.result(command), screen = played.screen))
                        true
                    }
                }
                is Played.Stopped -> failed(json, played.said, last.copy(told = emptyList(), log = emptyList()))
            }
        }

        private fun failed(command: JsonElement, error: String, screen: Screen): Boolean {
            failed = true
            write(envelope(step, command, error = error, screen = screen))
            return false
        }
    }

    private fun words(box: BlackBox, seed: String, resume: String?, screen: Screen, input: Sequence<String>, write: (String) -> Unit): Int {
        var now = screen
        write("${if (resume == null) "Seed $seed" else "Loaded $resume"}. Type a number or label, or: act <ids…>, save [name], saves, load <name>, delete <name>, restart [seed], json, quit.\n")
        write("${now.text()}\n> ")
        for (line in input) {
            val text = line.trim()
            if (text == "quit") break
            if (text == "json") {
                write("${pretty.encodeToString(JsonObject.serializer(), now.json())}\n")
            } else if (text.isNotEmpty()) {
                val told = try {
                    val command = commandIn(text)
                    when (val played = box.play(command)) {
                        is Played.Shown -> {
                            now = played.screen
                            played.refused?.said(command) ?: played.told(command)
                        }
                        is Played.Stopped -> played.said
                    }
                } catch (refused: IllegalArgumentException) {
                    refused.message.orEmpty()
                }
                write("$told\n")
            }
            write("> ")
        }
        return 0
    }

    /** The command a player's [text] gives in words: a command's word and what follows it, else a choice named. */
    private fun commandIn(text: String): Command {
        val parts = text.split(Regex("\\s+"))
        val rest = parts.drop(1)
        val name = rest.joinToString(" ")
        return when (parts.first().lowercase()) {
            "act" -> Command.Act(rest)
            "save" -> Command.Save(name.ifEmpty { now().toString().replace(Regex("[:.]"), "-") })
            "saves" -> Command.ListSaves
            "load" -> Command.Load(name.also { require(it.isNotEmpty()) { "Load a save by its name: load <name>" } })
            "delete" -> Command.Delete(name.also { require(it.isNotEmpty()) { "Delete a save by its name: delete <name>" } })
            "restart" -> Command.Restart(name.ifEmpty { randomSeed() })
            else -> Command.Choose(if (text.all { it in '0'..'9' }) Pick.Place(text.toDouble()) else Pick.Text(text))
        }
    }
}

/** One line of a script's output, its line end too; the result and the error are left out when there are none, the screen too. */
private fun envelope(step: Int, command: JsonElement, result: JsonElement? = null, error: String? = null, screen: Screen?): String =
    JsonObject(
        listOfNotNull(
            "version" to JsonPrimitive(VERSION),
            "step" to JsonPrimitive(step),
            "command" to command,
            result?.let { "result" to it },
            error?.let { "error" to JsonPrimitive(it) },
            screen?.let { "screen" to it.json() },
        ).toMap(),
    ).toString() + "\n"

/** What a command taken gives beyond its screen: a listing's saves, a restart's seed. */
private fun Played.Shown.result(command: Command): JsonElement? = when (command) {
    is Command.Restart -> JsonObject(mapOf("seed" to JsonPrimitive(command.seed)))
    Command.ListSaves -> saves?.let { kept -> JsonArray(kept.map { it.json() }) }
    is Command.Start, is Command.Choose, is Command.Act, is Command.Save, is Command.Load, is Command.Delete -> null
}

/** What a command taken tells a player in words: a save kept, deleted or listed, else the screen. */
private fun Played.Shown.told(command: Command): String = when (command) {
    is Command.Save -> "Saved as ${command.name}."
    is Command.Delete -> "Deleted."
    Command.ListSaves -> saves.orEmpty().joinToString("\n") { save ->
        "  ${save.name ?: "(autosave)"}  (${save.adventure}, ${save.steps} steps${if (save.ended) ", ended" else ""})"
    }.ifEmpty { "No saves." }
    is Command.Start, is Command.Choose, is Command.Act, is Command.Load, is Command.Restart -> screen.text()
}

/** This, but a refusal stopping it: a save taken up at the start that is not there starts nothing. */
private fun Played.refusedAsStopped(command: Command): Played =
    if (this is Played.Shown && refused != null) Played.Stopped(refused.said(command)) else this

/** Why the game would not take [command], in words. */
private fun Refusal.said(command: Command): String {
    val named = when (command) {
        is Command.Choose -> when (val pick = command.pick) {
            is Pick.Place -> if (pick.number % 1.0 == 0.0) pick.number.toLong().toString() else pick.number.toString()
            is Pick.Text -> "\"${pick.text}\""
        }
        is Command.Act -> command.ids.joinToString(", ") { "\"$it\"" }
        is Command.Save -> command.name
        is Command.Load -> command.name
        is Command.Delete -> command.name
        is Command.Start, is Command.Restart, Command.ListSaves -> ""
    }
    return when (this) {
        Refusal.NotAChoice -> when {
            command is Command.Act -> "Not every one of $named was on screen when its turn came"
            command is Command.Choose && command.pick is Pick.Place -> "There is no choice $named on screen"
            else -> "$named isn't one of the choices on screen"
        }
        Refusal.Ambiguous -> "$named matches more than one choice; use its number or id"
        Refusal.NoSuchSave -> "There is no save $named"
    }
}

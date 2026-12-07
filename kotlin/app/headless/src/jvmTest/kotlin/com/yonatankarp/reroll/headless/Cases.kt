package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.blackbox.Command
import com.yonatankarp.reroll.blackbox.Pick
import com.yonatankarp.reroll.blackbox.Played
import com.yonatankarp.reroll.blackbox.Refusal
import com.yonatankarp.reroll.blackbox.Screen
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.state.EndReason
import it.krzeminski.snakeyaml.engine.kmp.api.Load
import java.nio.file.Path
import kotlin.io.path.readText

/** The repository, whose `tests/fixtures` holds the d6 packs and whose `kotlin/testing/blackbox` holds the cases. */
internal val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

/** Where the black-box cases and their corpus are kept. */
private val blackbox: Path = repository.resolve("kotlin/testing/blackbox")

/**
 * A black-box case recorded from the old game: the [adventure] of the [pack] it plays, its [name], the [milestone] it
 * must pass by, and each step: the command given and what it showed, its core screen and its refusal. The first step
 * is the start.
 */
internal class Case(val pack: String, val adventure: String, val name: String, val milestone: String, val steps: List<Pair<Command, Played.Shown>>) {
    val commands: List<Command> get() = steps.map { it.first }

    val shown: List<Played> get() = steps.map { it.second }

    companion object {
        /** The case [name] of the d6 pack's [adventure], as recorded; its JSON is read as the YAML it also is. */
        fun of(adventure: String, name: String): Case {
            val case = Load().loadOne(blackbox.resolve("cases/d6/$adventure/$name.json").readText())
            return Case(
                case.at("pack").text(), case.at("adventure").text(), case.at("name").text(), case.at("milestone").text(),
                case.at("steps").items().map { step ->
                    step.at("command").command() to Played.Shown(step.at("screen").screen(), step.at("refused").refusal())
                },
            )
        }
    }
}

/** Each case the corpus lists, by its pack, adventure, name and milestone. */
internal val corpus: List<List<String>> by lazy {
    Load().loadOne(blackbox.resolve("corpus.json").readText()).at("cases").items().map { case ->
        listOf("pack", "adventure", "name", "milestone").map { case.at(it).text() }
    }
}

/** The name of each case file of the d6 pack's [adventure]. */
internal fun casesOf(adventure: String): List<String> =
    blackbox.resolve("cases/d6/$adventure").toFile().list().orEmpty().map { it.removeSuffix(".json") }.sorted()

private fun Any?.command(): Command = when (this) {
    is Number -> Command.Choose(Pick.Place(toDouble()))
    is String -> Command.Choose(Pick.Text(this))
    is Map<*, *> -> {
        val (key, value) = entries.single()
        when (key) {
            "start" -> Command.Start(
                PluginId.of(value.at("adventure").text()), value.at("seed").text(),
                value.optional("settings")?.entriesAsText().orEmpty(),
            )
            "choose" -> value.command()
            "act" -> Command.Act(value.items().map { it.text() })
            "save" -> Command.Save(value.text())
            "load" -> Command.Load(value.text())
            "restart" -> Command.Restart(value.text())
            "delete" -> Command.Delete(value.text())
            "saves" -> Command.ListSaves
            else -> error("Not a command: $this")
        }
    }
    else -> error("Not a command: $this")
}

private fun Any?.screen() = Screen(
    at("scene").textOrNull(), at("told").items().map { it.text() }, at("decision").textOrNull(),
    at("actor").textOrNull()?.let(::ActorId), at("prompt").textOrNull(),
    at("choices").items().map { Option(Option.Id(it.at("id").text()), it.at("label").text()) }, at("ended").textOrNull()?.ending(),
)

private fun String.ending(): EndReason = when (this) {
    "ending" -> EndReason.Ending
    "deadEnd" -> EndReason.DeadEnd
    "defeat" -> EndReason.Defeat
    else -> error("No way to end: $this")
}

private fun Any?.refusal(): Refusal? = when (val code = textOrNull()) {
    null -> null
    "notAChoice" -> Refusal.NotAChoice
    "ambiguous" -> Refusal.Ambiguous
    "noSuchSave" -> Refusal.NoSuchSave
    else -> error("No refusal: $code")
}

private fun Any?.at(key: String): Any? = when (this) {
    is Map<*, *> -> this[key]
    else -> error("Not a map: $this")
}

private fun Any?.optional(key: String): Any? = when (this) {
    is Map<*, *> -> this[key]
    else -> null
}

private fun Any?.entriesAsText(): Map<String, String> = when (this) {
    is Map<*, *> -> entries.associate { (key, value) -> key.text() to value.text() }
    else -> error("Not a map: $this")
}

private fun Any?.items(): List<Any?> = when (this) {
    is List<*> -> this
    else -> error("Not a list: $this")
}

private fun Any?.textOrNull(): String? = when (this) {
    null -> null
    else -> text()
}

private fun Any?.text(): String = when (this) {
    is String -> this
    else -> error("Not text: $this")
}

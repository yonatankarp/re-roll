package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.blackbox.Command
import com.yonatankarp.reroll.blackbox.KeptSave
import com.yonatankarp.reroll.blackbox.Played
import com.yonatankarp.reroll.blackbox.Refusal
import com.yonatankarp.reroll.blackbox.Screen
import com.yonatankarp.reroll.blackbox.commandOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.state.EndReason
import it.krzeminski.snakeyaml.engine.kmp.api.Load
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText

/**
 * The repository, whose `testing/d6` holds the d6 packs, whose `plugins` holds the D&D adventures and whose
 * `testing/blackbox` holds the cases.
 */
internal val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

/** Where the black-box cases and their corpus are kept. */
private val blackbox: Path = repository.resolve("testing/blackbox")

/** The contract the cases are recorded under, the only one the runner plays. */
private const val CONTRACT = "blackbox/1"

/** A case as the corpus lists it: the [adventure] of the [pack] it plays, its [name], and the [milestone] it must pass by. */
internal data class Listed(val pack: String, val adventure: String, val name: String, val milestone: String)

/**
 * A recorded black-box case: what it is, [listed] as its own file names it, and each step: the
 * command given and what it showed, its core screen, its refusal and, for a listing, the saves. The first step is the
 * start.
 */
internal class Case(val listed: Listed, val steps: List<Pair<Command, Played.Shown>>) {
    val commands: List<Command> get() = steps.map { it.first }

    val shown: List<Played> get() = steps.map { it.second }

    companion object {
        /**
         * The case [name] of the [pack]'s [adventure], as recorded in [folder] of the black box; its JSON is read as the
         * YAML it also is. A case recorded under another contract than the runner's is refused.
         */
        fun of(pack: String, adventure: String, name: String, folder: String = "cases"): Case {
            val text = blackbox.resolve("$folder/$pack/$adventure/$name.json").readText()
            val case = Load().loadOne(text)
            val commands = Json.parseToJsonElement(text).jsonObject.getValue("steps").jsonArray.map { commandOf(it.jsonObject.getValue("command")) }
            val contract = case.at("contract").text()
            require(contract == CONTRACT) { "The case $adventure/$name is recorded under $contract, not $CONTRACT" }
            return Case(
                Listed(case.at("pack").text(), case.at("adventure").text(), case.at("name").text(), case.at("milestone").text()),
                case.at("steps").items().zip(commands) { step, command ->
                    command to
                        Played.Shown(step.at("screen").screen(), step.at("refused").refusal(), step.optional("saves")?.items()?.map { it.keptSave() })
                },
            )
        }
    }
}

/** Each case the corpus lists, in its order; a corpus written under another contract than the runner's is refused. */
internal val corpus: List<Listed> by lazy {
    val corpus = Load().loadOne(blackbox.resolve("corpus.json").readText())
    val contract = corpus.at("contract").text()
    require(contract == CONTRACT) { "The corpus is written under $contract, not $CONTRACT" }
    corpus.at("cases").items().map { case ->
        Listed(case.at("pack").text(), case.at("adventure").text(), case.at("name").text(), case.at("milestone").text())
    }
}

/** Where the earlier game's recordings of the D&D cases this game has recorded afresh are kept, as `cases/` keeps a case. */
internal const val EARLIER = "earlier"

/** Whether the earlier game's recording of this case is kept apart under [EARLIER]. */
internal fun Listed.keptEarlier(): Boolean = blackbox.resolve("$EARLIER/$pack/$adventure/$name.json").exists()

/**
 * Each case of [pack] kept as a file in [folder] of the black box, by the folder of its adventure and its name,
 * whatever the corpus lists.
 */
internal fun keptCases(pack: String, folder: String = "cases"): List<Pair<String, String>> =
    blackbox.resolve("$folder/$pack").listDirectoryEntries().sorted().flatMap { adventure ->
        adventure.listDirectoryEntries().sorted().map { adventure.name to it.name.removeSuffix(".json") }
    }

private fun Any?.screen() = Screen(
    at("scene").textOrNull(), at("told").items().map { it.text() }, at("decision").textOrNull(),
    at("actor").textOrNull()?.let(::ActorId), at("prompt").textOrNull(),
    at("choices").items().map { Option(Option.Id(it.at("id").text()), it.at("label").text()) }, at("ended").textOrNull()?.ending(),
    at("shown").at("log").items().map { Line(it.at("kind").text().kind(), it.at("text").text()) },
    at("shown").at("details").entriesAsText().mapKeys { (choice, _) -> Option.Id(choice) },
    at("shown").at("party").items().map { it.sheet() },
    at("shown").at("playerDied").truth(),
    at("shown").at("endsEarly").items().map { Option.Id(it.text()) }.toSet(),
    at("shown").at("ending").textOrNull(),
    at("shown").at("card")?.let { card -> Screen.Card(card.at("title").text(), card.at("lines").items().map { it.text() }, card.at("footer").textOrNull()) },
    at("shown").at("combat")?.let { fight -> Screen.Fight(fight.at("title").text(), fight.at("combatants").items().map { it.combatant() }) },
)

private fun Any?.combatant() = Screen.Combatant(
    at("name").text(), at("side").text().side(), at("active").truth(), at("details").items().map { it.text() },
    at("status").textOrNull()?.status(),
)

private fun String.side(): Combat.Side = when (this) {
    "Ally" -> Combat.Side.Ally
    "Enemy" -> Combat.Side.Enemy
    else -> error("No side: $this")
}

private fun String.status(): Screen.Status = when (this) {
    "dying" -> Screen.Status.Dying
    "stable" -> Screen.Status.Stable
    "dead" -> Screen.Status.Dead
    else -> error("No status: $this")
}

private fun Any?.keptSave() = KeptSave(
    when (val kind = at("kind").text()) {
        "autosave" -> SaveCard.Kind.Autosave
        "manual" -> SaveCard.Kind.Manual
        else -> error("No kind of save: $kind")
    },
    at("name").textOrNull(), PluginId.of(at("adventure").text()), at("steps").whole(), at("ended").truth(),
)

private fun Any?.whole(): Int = when (this) {
    is Int -> this
    else -> error("Not a whole number: $this")
}

private fun String.kind(): Line.Kind = when (this) {
    "scene" -> Line.Kind.Scene
    "event" -> Line.Kind.Event
    else -> error("No kind of line: $this")
}

private fun Any?.sheet() = Sheet(
    ActorId(at("id").text()), at("title").text(), at("subtitle").textOrNull(),
    at("summary").items().map { Sheet.Row(it.at("label").text(), it.at("value").text()) },
    at("tags").items().map { it.text() },
)

private fun Any?.truth(): Boolean = when (this) {
    is Boolean -> this
    else -> error("Not true or false: $this")
}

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

internal fun Any?.at(key: String): Any? = when (this) {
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

internal fun Any?.items(): List<Any?> = when (this) {
    is List<*> -> this
    else -> error("Not a list: $this")
}

private fun Any?.textOrNull(): String? = when (this) {
    null -> null
    else -> text()
}

internal fun Any?.text(): String = when (this) {
    is String -> this
    else -> error("Not text: $this")
}

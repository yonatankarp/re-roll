package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.play.SuggestAnswer
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.ListAdventuresService
import com.yonatankarp.reroll.application.usecase.LoadRunService
import com.yonatankarp.reroll.application.usecase.ReplayRunService
import com.yonatankarp.reroll.application.usecase.SaveRunService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.application.usecase.SuggestAnswerService
import com.yonatankarp.reroll.bot.BotRun
import com.yonatankarp.reroll.bot.Outcome
import com.yonatankarp.reroll.bot.RandomBot
import com.yonatankarp.reroll.bot.Report
import com.yonatankarp.reroll.bot.Tested
import com.yonatankarp.reroll.headless.replay.ReloadedAndReplayed
import com.yonatankarp.reroll.installed.DND_PLUGINS
import com.yonatankarp.reroll.installed.contentRoots
import com.yonatankarp.reroll.installed.dndAdventures
import com.yonatankarp.reroll.installed.outsideNotice
import com.yonatankarp.reroll.json.store.FileSaveStore
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.rootsOutside
import java.nio.file.Files
import java.nio.file.Path
import kotlin.system.exitProcess

/** The random runs of each shipped adventure the soak plays. */
private const val RANDOM = 120

/** The runs of each shipped adventure the soak plays again with the tactics, resting wherever a scene allows. */
private const val SMART = 40

/** The random runs of each adventure of the books the soak plays: they are long, and other checks play them smart. */
private const val BOOK = 8

/** The decisions answered in a run at most: a long adventure played to its end takes over a thousand. */
private const val LIMIT = 5000

/**
 * The soak, run from the repository's folder: many seeds of every D&D adventure under the content roots (`RE_ROLL_ROOTS`
 * naming others, separated by commas), each run that ended saved, taken up again and played again from its seed.
 */
fun main() {
    exitProcess(soak(Path.of("").toAbsolutePath(), System.getenv("RE_ROLL_ROOTS"), RANDOM, SMART, BOOK, ::println, System.err::println))
}

/**
 * Plays every D&D adventure under [storage]'s content roots, or the roots [written] in their place, writing each
 * adventure's counts to [out] and its failures to [err], and gives the exit code. Each shipped adventure is played
 * [random] times at random and [smart] times with the tactics and rests; it fails on any run that does not end, ends
 * otherwise when played again or taken up from its save, and on any scene its random runs never enter. Each other
 * adventure, one of the books, is played [book] times at random and fails the same way, except that a run still going
 * after the most decisions a run answers passes, and so does one that cannot be opened, which is told. A root that would read outside the storage is refused, playing
 * nothing (2); one that is a link leading outside it is told and the rest played, never passing (at least 1).
 */
internal fun soak(storage: Path, written: String?, random: Int, smart: Int, book: Int, out: (String) -> Unit, err: (String) -> Unit): Int {
    val roots = contentRoots(written)
    val content = try {
        dndAdventures(storage, roots)
    } catch (refused: IllegalArgumentException) {
        err(refused.message.orEmpty())
        return 2
    }
    var code = if (rootsOutside(Folders(storage), roots).onEach { err(outsideNotice(it)) }.isEmpty()) 0 else 1
    val shipped = ListAdventuresService(dndAdventures(storage, listOf(DND_PLUGINS)))().map { it.id }.toSet()
    val saves = Files.createTempDirectory("soak")
    try {
        for (adventure in ListAdventuresService(content)().map { it.id }) {
            code = if (adventure in shipped) {
                maxOf(
                    code,
                    played(content, saves, adventure, "random", random, null, strict = true, out, err),
                    played(content, saves, adventure, "smart", smart, SuggestAnswerService, strict = true, out, err),
                )
            } else {
                maxOf(code, played(content, saves, adventure, "random", book, null, strict = false, out, err))
            }
        }
    } finally {
        saves.toFile().deleteRecursively()
    }
    return code
}

/**
 * [runs] runs of [adventure], told as [name], from the bot's own seeds, at random or with [tactics] and resting, each
 * run that ended saved in [saves] and taken up again; [strict] for the adventures the game ships, whose every scene a
 * random run must enter and whose every run must end, and which must open. Gives 1 when it failed, else 0.
 */
private fun played(
    content: ContentSource,
    saves: Path,
    adventure: PluginId,
    name: String,
    runs: Int,
    tactics: SuggestAnswer?,
    strict: Boolean,
    out: (String) -> Unit,
    err: (String) -> Unit,
): Int {
    val store = FileSaveStore(saves)
    val replay = ReloadedAndReplayed(SaveRunService(store), LoadRunService(content, store), ReplayRunService)
    val bot = RandomBot(StartRunService(content, NumberedSeeds("bot"), autosave = null), AnswerDecisionService(autosave = null), replay, LIMIT, tactics = tactics, rest = tactics != null)
    val report = when (val tested = bot.test(adventure, runs)) {
        is Tested.Reported -> tested.report
        // A book's adventure may need what the game does not play yet, as a world plugin; that is told, not failed.
        is Tested.Refused -> {
            out("$adventure $name: not opened, ${tested.issues.size} issues")
            tested.issues.forEach { err("  $adventure: $it") }
            return if (strict) 1 else 0
        }
    }
    val failures = report.failures.filter { strict || it.outcome !is Outcome.TooLong }
    val unvisited = report.unvisited.takeIf { strict && tactics == null }.orEmpty()
    out("$adventure $name: $runs runs, endings ${endings(report)}, ${report.defeats} defeats, ${failures.size} failures")
    failures.forEach { err("  $adventure ${it.seed}: ${said(it)}") }
    if (unvisited.isNotEmpty()) err("  $adventure: no run entered ${unvisited.joinToString(", ")}")
    return if (failures.isEmpty() && unvisited.isEmpty()) 0 else 1
}

/** How many runs stopped in each scene, by the scene's id. */
private fun endings(report: Report): String =
    report.endings.entries.sortedBy { it.key?.toString() }.joinToString(", ", "{", "}") { (scene, count) -> "${scene ?: "none"}: $count" }

/** What went wrong with a run that failed. */
private fun said(run: BotRun): String = when (val outcome = run.outcome) {
    is Outcome.Ended -> when (val replay = outcome.replay) {
        Outcome.Ended.Replay.Same -> "played again the same"
        Outcome.Ended.Replay.Diverged -> "played again otherwise"
        is Outcome.Ended.Replay.Refused -> replay.said
    }
    is Outcome.DeadEnd -> "dead end at ${outcome.scene ?: "none"}"
    is Outcome.TooLong -> "still going at ${outcome.scene ?: "none"}"
    is Outcome.Broke -> outcome.said
}

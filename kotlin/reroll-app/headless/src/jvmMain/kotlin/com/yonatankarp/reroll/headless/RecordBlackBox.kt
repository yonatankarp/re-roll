@file:OptIn(ExperimentalPathApi::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.ReplayRunService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.application.usecase.SuggestAnswerService
import com.yonatankarp.reroll.blackbox.BotAnswers
import com.yonatankarp.reroll.blackbox.ListedCase
import com.yonatankarp.reroll.blackbox.Recorded
import com.yonatankarp.reroll.blackbox.Recorder
import com.yonatankarp.reroll.blackbox.corpusOf
import com.yonatankarp.reroll.blackbox.stampOf
import com.yonatankarp.reroll.bot.Outcome
import com.yonatankarp.reroll.bot.RandomBot
import com.yonatankarp.reroll.bot.Tested
import com.yonatankarp.reroll.installed.DND_PLUGINS
import com.yonatankarp.reroll.installed.dndAdventures
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.turn.Input
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteIfExists
import kotlin.io.path.deleteRecursively
import kotlin.io.path.exists
import kotlin.io.path.isRegularFile
import kotlin.io.path.readText
import kotlin.io.path.relativeTo
import kotlin.io.path.walk
import kotlin.io.path.writeText
import kotlin.system.exitProcess

/** Where the black-box corpus and its cases are kept, from the repository's folder. */
internal const val BLACKBOX_CASES = "kotlin/testing/blackbox"

/** The most decisions the bot answers in a case's run before the case is refused as too long to record. */
private const val BOT_DECISIONS = 600

private const val CHECK = "--check"
private const val CASES = "--cases="

/**
 * The black-box cases recorded afresh, run from the repository's folder: `[--check] [--cases=<folder>]`. Each case the
 * corpus lists is played from its start, its commands or its bot's answers, over its pack as it ships, and its file
 * rewritten where the recording differs, stamped with the commit it is recorded at; a case that records the same is
 * left as it is, its stamp too, and a case file the corpus does not list is removed. Under `--check` nothing is
 * written: each case that would change is told, and the check fails.
 */
fun main(args: Array<String>) {
    exitProcess(recordBlackBox(Path.of("").toAbsolutePath(), args.toList(), { gitStamp(Path.of("").toAbsolutePath()) }, ::println, System.err::println))
}

/**
 * Records the cases of the corpus under [repository] as [args] ask, a changed case stamped with what [stamp] gives,
 * writing what it did to [out] and what failed to [err], and gives the exit code: 0 when every case is recorded, and
 * under `--check` when none would change; 1 when a case cannot be recorded or, under `--check`, one would change; 2,
 * recording nothing, when the arguments or the corpus are refused. The stamp is asked for once, when a case changes.
 */
internal fun recordBlackBox(repository: Path, args: List<String>, stamp: () -> String, out: (String) -> Unit, err: (String) -> Unit): Int {
    val unknown = args.filterNot { it == CHECK || it.startsWith(CASES) }
    if (unknown.isNotEmpty()) {
        err("Not an option: ${unknown.joinToString(" ")}. Usage: recordBlackBox [$CHECK] [${CASES}<folder>]")
        return 2
    }
    val check = CHECK in args
    val folder = repository.resolve(args.lastOrNull { it.startsWith(CASES) }?.removePrefix(CASES) ?: BLACKBOX_CASES)
    val saves = Files.createTempDirectory("blackbox-")
    try {
        val fresh = try {
            freshCases(repository, folder, saves)
        } catch (refused: IllegalArgumentException) {
            err("The corpus in $folder cannot be read: ${refused.message}")
            return 2
        }
        return recorded(fresh, folder, check, lazy(stamp), out, err)
    } finally {
        saves.deleteRecursively()
    }
}

private fun recorded(fresh: List<FreshCase>, folder: Path, check: Boolean, stamp: Lazy<String>, out: (String) -> Unit, err: (String) -> Unit): Int {
    var code = 0
    var screens = 0
    val written = mutableListOf<String>()
    for (case in fresh) {
        when (val recorded = case.recorded) {
            is Recorded.Failed -> {
                err(recorded.said)
                code = 1
            }
            is Recorded.Case -> {
                screens += recorded.screens
                if (recorded.text == case.kept) continue
                val line = case.differsFrom()
                if (check) {
                    out("drift ${case.listed.path}: ${line?.let { "differs from line $it" } ?: "no recording"}")
                    code = 1
                } else {
                    when (val again = case.recordedAgain(stamp.value)) {
                        is Recorded.Case -> {
                            val file = folder.resolve("cases/${case.listed.path}")
                            file.parent.createDirectories()
                            file.writeText(again.text)
                            written += case.listed.path
                        }
                        is Recorded.Failed -> {
                            err(again.said)
                            code = 1
                        }
                    }
                }
            }
        }
    }
    val listed = fresh.map { it.listed.path }.toSet()
    for (path in keptPaths(folder).filterNot { it in listed }) {
        if (check) {
            out("drift $path: not in the corpus")
            code = 1
        } else {
            folder.resolve("cases/$path").deleteIfExists()
            out("removed $path, which the corpus does not list")
        }
    }
    written.forEach { out("recorded $it afresh") }
    out("${fresh.size} cases, $screens screens, ${if (check) "checked" else "${written.size} recorded afresh"}")
    return code
}

/**
 * A case of the corpus recorded afresh, beside the file [kept] for it, none where there is none: [recorded] under the
 * stamp the kept file has, so a case that records the same is the same text.
 */
internal class FreshCase(val listed: ListedCase, val kept: String?, val recorded: Recorded, private val recorder: Recorder) {
    /** The first line, counted from 1, where the recording differs from the one kept; none where none is kept. */
    fun differsFrom(): Int? {
        val was = kept?.lines() ?: return null
        val now = (recorded as? Recorded.Case)?.text?.lines() ?: return null
        return (0 until maxOf(was.size, now.size)).firstOrNull { was.getOrNull(it) != now.getOrNull(it) }?.plus(1)
    }

    /** The case recorded again under [stamp]. */
    fun recordedAgain(stamp: String): Recorded = recorder.record(listed, stamp)
}

/**
 * Every case the corpus in [folder] lists, in its order, recorded afresh over the packs under [repository], each with
 * a folder of saves of its own under [saves], and set beside the file kept for it.
 */
internal fun freshCases(repository: Path, folder: Path, saves: Path): List<FreshCase> {
    val recorder = recorder(repository, saves)
    val corpus = folder.resolve("corpus.json")
    require(corpus.isRegularFile()) { "there is no corpus.json" }
    return corpusOf(corpus.readText()).map { case ->
        val file = folder.resolve("cases/${case.path}")
        val kept = file.takeIf { it.isRegularFile() }?.readText()
        val stamp = kept?.let(::stampOf) ?: "unrecorded"
        FreshCase(case, kept, recorder.record(case, stamp), recorder)
    }
}

/** The recorder over the packs under [repository], each case played with a new folder of saves under [saves]. */
private fun recorder(repository: Path, saves: Path): Recorder {
    val packs = mutableMapOf<String, ContentSource>()
    val content = { pack: String -> packs.getOrPut(pack) { packOf(repository, pack) } }
    return Recorder(
        boxFor = { pack -> blackBox(content(pack), Files.createTempDirectory(saves, "case-")) },
        botAnswers = { case, smart -> botRun(content(case.pack), case, smart) },
    )
}

/** The adventures of [pack] as they ship under [repository]. */
private fun packOf(repository: Path, pack: String): ContentSource = when (pack) {
    "d6" -> d6Adventures(repository, listOf(D6_PACKS))
    "dnd" -> dndAdventures(repository, listOf(DND_PLUGINS))
    else -> throw IllegalArgumentException("No pack $pack")
}

/** The bot's run of [case] from its seed with its settings, its tactics the rule system's when [smart]. */
private fun botRun(content: ContentSource, case: ListedCase, smart: Boolean): BotAnswers {
    val seed = Seed.parse(case.seed) ?: return BotAnswers.Unfinished("No seed: ${case.seed}")
    val settings = case.settings.orEmpty().map { (setting, option) -> SystemSetting.Id(setting) to Option.Id(option) }.toMap()
    val bot = RandomBot(
        StartRunService(content, CaseSeed(seed), autosave = null), AnswerDecisionService(autosave = null), ReplayRunService,
        BOT_DECISIONS, settings, SuggestAnswerService.takeIf { smart },
    )
    val run = when (val tested = bot.test(case.adventure, runs = 1)) {
        is Tested.Reported -> tested.report.runs.single()
        is Tested.Refused -> return BotAnswers.Unfinished(tested.issues.joinToString("; "))
    }
    return when (val outcome = run.outcome) {
        is Outcome.Ended, is Outcome.DeadEnd -> BotAnswers.Given(run.inputs.filterIsInstance<Input.Answer>())
        is Outcome.TooLong -> BotAnswers.Unfinished("the bot took over $BOT_DECISIONS decisions")
        is Outcome.Broke -> BotAnswers.Unfinished("the bot's run broke: ${outcome.said}")
    }
}

/** Every case file kept in [folder], by its path among the cases. */
private fun keptPaths(folder: Path): List<String> {
    val cases = folder.resolve("cases")
    if (!cases.exists()) return emptyList()
    return cases.walk().filter { it.isRegularFile() && it.toString().endsWith(".json") }.map { it.relativeTo(cases).joinToString("/") }.sorted().toList()
}

/**
 * The commit checked out under [repository], marked `+dirty` where the game's code or content differs from it, the
 * recordings themselves aside.
 */
private fun gitStamp(repository: Path): String {
    fun git(vararg args: String): String {
        val process = ProcessBuilder("git", *args).directory(repository.toFile()).redirectErrorStream(true).start()
        val text = process.inputStream.bufferedReader().readText().trim()
        check(process.waitFor() == 0) { "git ${args.joinToString(" ")} failed: $text" }
        return text
    }
    val head = git("rev-parse", "HEAD")
    val dirty = git("status", "--porcelain", "--", "kotlin", "plugins", ":(exclude)$BLACKBOX_CASES")
    return if (dirty.isEmpty()) head else "$head+dirty"
}

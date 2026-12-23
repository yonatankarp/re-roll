package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.installed.contentRoots
import com.yonatankarp.reroll.installed.dndAdventures
import com.yonatankarp.reroll.installed.outsideNotice
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.rootsOutside
import java.nio.file.Path
import kotlin.io.path.isRegularFile
import kotlin.io.path.readText
import kotlin.system.exitProcess

/**
 * The bot over the D&D adventures, run from the repository's folder: those the game ships and those of the books beside
 * them, or those of the roots `RE_ROLL_ROOTS` names instead, separated by commas:
 * `[runs] [adventure] [--seed-prefix=<prefix>] [--difficulty=<option>] [--smart] [--rests] [--check] [--bands=<file>]`,
 * `--check` holding the shipped adventures to [DND_DEFEAT_BANDS], or the adventures a bands file lists to its bands, so
 * the bands of adventures whose ids do not belong in this repository are kept beside them.
 */
fun main(args: Array<String>) {
    exitProcess(dndBot(Path.of("").toAbsolutePath(), System.getenv("RE_ROLL_ROOTS"), args.toList(), ::println, System.err::println))
}

/**
 * Plays as [args] ask over the D&D adventures under [storage]'s content roots, or the roots [written] in their place,
 * writing the reports to [out] and the refusals to [err], and gives the exit code. A root that would read outside the
 * storage as written is refused as the arguments are, playing nothing (2); one that is a link leading outside it is
 * told and the rest played, never passing (at least 1), since none of its adventures would be. A bands file is read at
 * its path from [storage], and none is read where no file is found there.
 */
internal fun dndBot(storage: Path, written: String?, args: List<String>, out: (String) -> Unit, err: (String) -> Unit): Int {
    val roots = contentRoots(written)
    val content = try {
        dndAdventures(storage, roots)
    } catch (refused: IllegalArgumentException) {
        err(refused.message.orEmpty())
        return 2
    }
    val outside = rootsOutside(Folders(storage), roots).onEach { err(outsideNotice(it)) }
    val code = botCommandLine(content, DND_DEFEAT_BANDS, readBands = { path -> bandsFileAt(storage, path) }).run(args, out, err)
    return if (outside.isEmpty()) code else maxOf(code, 1)
}

/** The text of the file at [path] from [storage], or none where there is no file to read. */
private fun bandsFileAt(storage: Path, path: String): String? =
    runCatching { storage.resolve(path) }.getOrNull()?.takeIf { it.isRegularFile() }?.readText()

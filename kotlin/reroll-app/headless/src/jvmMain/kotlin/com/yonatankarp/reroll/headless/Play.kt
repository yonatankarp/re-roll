package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.usecase.ListAdventuresService
import com.yonatankarp.reroll.blackbox.PlayCommandLine
import com.yonatankarp.reroll.installed.contentRoots
import com.yonatankarp.reroll.installed.dndAdventures
import com.yonatankarp.reroll.installed.outsideNotice
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.rootsOutside
import java.nio.file.Path
import java.util.UUID
import kotlin.io.path.readText
import kotlin.system.exitProcess

/**
 * The D&D adventures played with no window, run from the repository's folder over the same content roots as the D&D
 * bot (`RE_ROLL_ROOTS` naming others, separated by commas): `<adventure> [--seed=<seed>] [--difficulty=<option>]
 * [--saves=<folder>] [--script=<file>|-]`, the player's lines read from the standard input.
 */
fun main(args: Array<String>) {
    exitProcess(
        play(Path.of("").toAbsolutePath(), System.getenv("RE_ROLL_ROOTS"), args.toList(), generateSequence(::readlnOrNull), {
            print(it)
            System.out.flush()
        }, System.err::println),
    )
}

/**
 * Plays as [args] ask over the D&D adventures under [storage]'s content roots, or the roots [written] in their place,
 * reading the player's lines from [input], writing what the game shows to [write] and the refusals to [err], and gives
 * the exit code. Saves are kept in `saves` under the folder `--saves` names, the storage when none; a run with no seed
 * named starts from eight random hexadecimal digits. A root that would read outside the storage is refused as the
 * arguments are (2); one that is a link leading outside it is told, and the game played without it.
 */
internal fun play(storage: Path, written: String?, args: List<String>, input: Sequence<String>, write: (String) -> Unit, err: (String) -> Unit): Int {
    val roots = contentRoots(written)
    val content = try {
        dndAdventures(storage, roots)
    } catch (refused: IllegalArgumentException) {
        err(refused.message.orEmpty())
        return 2
    }
    rootsOutside(Folders(storage), roots).forEach { err(outsideNotice(it)) }
    return PlayCommandLine(
        ListAdventuresService(content),
        { saves -> blackBox(content, storage.resolve(saves ?: ".").resolve("saves")) },
        { UUID.randomUUID().toString().take(8) },
        { storage.resolve(it).readText() },
    ).run(args, input, write, err)
}

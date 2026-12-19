package com.yonatankarp.reroll.importer.dnd

import java.io.File

/**
 * The importer's command line: `<command> [--books <folder>] …`, the books folder being `books` under the folder it is
 * run from unless named. It exits 2, saying how it is used, when no command or one it does not know is named or
 * `--books` names no folder. Each command is ported apart, and one not ported yet is refused, exit 2.
 */
class ImportCommandLine(private val err: Appendable) {
    /** Runs [args], telling what went wrong on [err], and gives the exit code. */
    fun run(args: List<String>): Int {
        val invocation = invocationOf(args)
        if (invocation == null) {
            err.appendLine(USAGE)
            return 2
        }
        err.appendLine("${invocation.command.word} is not ported yet.")
        return 2
    }

    /** What [args] ask for, or null where they are refused. */
    fun invocationOf(args: List<String>): Invocation? {
        val command = ImportCommand.entries.find { it.word == args.firstOrNull() } ?: return null
        val rest = args.drop(1)
        val named = rest.indexOf("--books")
        val joined = rest.find { it.startsWith("--books=") }
        val books = when {
            joined != null -> joined.removePrefix("--books=").takeIf { it.isNotEmpty() }
            named != -1 -> rest.getOrNull(named + 1)?.takeUnless { it.startsWith("--") }
            else -> "books"
        } ?: return null
        return Invocation(command, File(books))
    }

    /** A [command] asked for, over the [books] folder. */
    data class Invocation(val command: ImportCommand, val books: File)
}

private val USAGE = "Usage: import <command> [--books <folder>] …\n" +
    ImportCommand.entries.joinToString("\n") { "  ${it.word} ${it.arguments}".trimEnd() }

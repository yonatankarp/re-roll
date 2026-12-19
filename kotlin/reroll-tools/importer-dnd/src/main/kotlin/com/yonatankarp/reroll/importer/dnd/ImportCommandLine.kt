package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.approve.ApproveRequest
import com.yonatankarp.reroll.importer.approve.approveImport
import com.yonatankarp.reroll.importer.library.buildLibrary
import com.yonatankarp.reroll.importer.picture.CwebpCodec
import com.yonatankarp.reroll.importer.picture.PictureCodec
import com.yonatankarp.reroll.importer.picture.convertBooks
import com.yonatankarp.reroll.importer.picture.gigabytes
import com.yonatankarp.reroll.importer.library.writeLibrary
import com.yonatankarp.reroll.importer.yaml.rewriteEntry
import java.io.File

/**
 * The importer's command line: `<command> [--books <folder>] …`, the books folder being `books` under the folder it is
 * run from unless named; a file named by `--input` is read from the folder it is run from. It exits 2, saying how it is used,
 * when no command or one it does not know is named, an option it does not know or one with no value is given, or a
 * command lacks what it needs. Each command is ported apart, and one not ported yet is refused, exit 2.
 */
class ImportCommandLine(private val out: Appendable, private val err: Appendable, private val codec: PictureCodec = CwebpCodec()) {
    /** Runs [args], telling what it did on [out] and what went wrong on [err], and gives the exit code. */
    fun run(args: List<String>): Int {
        val invocation = invocationOf(args) ?: return usage()
        return when (invocation.command) {
            ImportCommand.Library -> library(invocation)
            ImportCommand.Approve -> approve(invocation)
            ImportCommand.Webp -> webp(invocation)
            ImportCommand.Parse, ImportCommand.Extract, ImportCommand.Split, ImportCommand.Draft,
            ImportCommand.Glossary, ImportCommand.World, ImportCommand.Eval,
            -> notPorted(invocation.command)
        }
    }

    private fun notPorted(command: ImportCommand): Int {
        err.appendLine("${command.word} is not ported yet.")
        return 2
    }

    private fun usage(): Int {
        err.appendLine(USAGE)
        return 2
    }

    /** What [args] ask for, or null where they are refused. */
    fun invocationOf(args: List<String>): Invocation? {
        val options = mutableMapOf<String, String>()
        val flags = mutableSetOf<String>()
        val positionals = mutableListOf<String>()
        var index = 0
        while (index < args.size) {
            val arg = args[index++]
            if (!arg.startsWith("--")) {
                positionals += arg
                continue
            }
            val name = arg.removePrefix("--").substringBefore('=')
            when {
                name in FLAGS && '=' !in arg -> flags += name
                name in OPTIONS && '=' in arg -> options[name] = arg.substringAfter('=')
                name in OPTIONS -> options[name] = args.getOrNull(index++)?.takeUnless { it.startsWith("--") } ?: return null
                else -> return null
            }
        }
        val command = ImportCommand.entries.find { it.word == positionals.firstOrNull() } ?: return null
        val books = options["books"] ?: "books"
        if (books.isEmpty()) return null
        return Invocation(command, File(books), OPTION_DEFAULTS + options, flags)
    }

    // One Markdown file per section, written by code, for reading and DM prep.
    private fun library(invocation: Invocation): Int {
        val id = invocation.options["plugin"]
        val input = invocation.options["input"]
        if (id == null || input == null || !PLUGIN_ID.matches(id)) return usage()
        val systemKind = if (invocation.options["system"] == DND) ::libraryKindOf else { _: String -> null }
        val library = buildLibrary(File(input).readText(), systemKind)
        writeLibrary(invocation.books.resolve("library").resolve(id), id, library)
        val kinds = library.entries.groupingBy { it.kind.word }.eachCount()
        val words = library.entries.sumOf { it.words }
        val counted = kinds.entries.joinToString(",", "{", "}") { (kind, count) -> "\"$kind\":$count" }
        out.appendLine("$id: ${library.entries.size} sections, $words words $counted")
        return 0
    }

    // Drafts never load in the game: approving copies them where the rules are read, merging with any hand edits.
    private fun approve(invocation: Invocation): Int {
        val options = invocation.options
        val plugin = options["plugin"]
        val folder = options["kind"]
        val slugs = if ("all" in invocation.flags) null else options["slugs"]?.split(",")
        if (options["system"] != DND || folder == null || plugin == null || ("all" !in invocation.flags && slugs == null)) return usage()
        val base = options["base"]?.let(::File)
        val dryRun = "dry-run" in invocation.flags
        val request = ApproveRequest(
            invocation.books, DND, plugin, folder, slugs, checkNotNull(options["requires"]),
            readBase = base?.let { folder -> { slug: String -> folder.resolve("$slug.yaml").takeIf { it.isFile }?.readText() } },
            dryRun = dryRun,
        )
        val result = approveImport(request, ::rewriteEntry)
        if (dryRun) out.appendLine("Dry run: nothing written.")
        out.appendLine("Approved: ${result.approved.size}")
        if (result.missing.isNotEmpty()) out.appendLine("Not found: ${result.missing.joinToString(", ")}")
        if (result.merged.isNotEmpty()) out.appendLine("Merged, keeping their hand edits: ${result.merged.joinToString(", ")}")
        if (result.noBase.isNotEmpty()) {
            out.appendLine("Kept as they are, with no earlier draft to merge against (pass --base): ${result.noBase.joinToString(", ")}")
        }
        if (result.conflicts.isNotEmpty()) {
            out.appendLine("Conflicts, where the hand edit was kept over the draft's change: ${result.conflicts.size}")
            result.conflicts.forEach { out.appendLine("  ${it.slug} ${it.path}") }
        }
        if (!dryRun) out.appendLine(CHECK_PACK)
        return 0
    }

    // The books' pictures as WebP, battle maps cropped to the part their fights use.
    private fun webp(invocation: Invocation): Int {
        val report = convertBooks(invocation.books, codec) { out.appendLine(it) }
        out.appendLine()
        out.appendLine("Converted ${report.converted} pictures, cropped ${report.cropped.size} battle maps.")
        out.appendLine("Pictures: ${gigabytes(report.bytesBefore)} before, ${gigabytes(report.bytesAfter)} after.")
        report.cropped.forEach { out.appendLine("cropped: $it") }
        report.uncropped.forEach { out.appendLine("uncropped (a scene shows it whole): $it") }
        report.shrunk.forEach { out.appendLine("shrunk: $it") }
        report.skipped.forEach { out.appendLine("skipped: $it") }
        report.missing.forEach { out.appendLine("missing (not in the books in any format): $it") }
        return 0
    }

    /** A [command] asked for, over the [books] folder, with its [options] by name and the [flags] given. */
    data class Invocation(val command: ImportCommand, val books: File, val options: Map<String, String>, val flags: Set<String>)
}

private const val DND = "dnd5.5e"

// The plugins are checked by the harness, which wires D&D's whole check; the importer does not run it.
private const val CHECK_PACK = "check-pack: run ./gradlew :reroll-app:headless:checkPack to check the plugins"
private val PLUGIN_ID = Regex("[a-z0-9][a-z0-9-]*")

// The options each command may take, and the defaults of those that have one.
private val OPTIONS = setOf(
    "books", "plugin", "kind", "input", "library", "system", "requires", "slugs", "server", "encodings", "output", "base",
)
private val FLAGS = setOf("all", "allow-remote", "dry-run")
private val OPTION_DEFAULTS = mapOf("system" to DND, "requires" to "srd52", "server" to "http://127.0.0.1:8181")

private val USAGE = "Usage: import <command> [--books <folder>] …\n" +
    ImportCommand.entries.joinToString("\n") { "  ${it.word} ${it.arguments}".trimEnd() }

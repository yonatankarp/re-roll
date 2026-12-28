package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.GLOSSARY_BOOKS
import com.yonatankarp.reroll.dnd.yaml.GLOSSARY_KINDS
import com.yonatankarp.reroll.dnd.yaml.GLOSSARY_TERMS
import com.yonatankarp.reroll.dnd.yaml.RulesRead
import com.yonatankarp.reroll.importer.approve.ApproveRequest
import com.yonatankarp.reroll.importer.approve.approveImport
import com.yonatankarp.reroll.importer.dnd.srd.SrdChapter
import com.yonatankarp.reroll.importer.dnd.srd.srdLibrary
import com.yonatankarp.reroll.importer.draft.SourceRequest
import com.yonatankarp.reroll.importer.draft.importParsed
import com.yonatankarp.reroll.importer.draft.importSource
import com.yonatankarp.reroll.importer.draft.splitSource
import com.yonatankarp.reroll.importer.draft.writeWhole
import com.yonatankarp.reroll.importer.glossary.GlossaryTerm
import com.yonatankarp.reroll.importer.glossary.writeGlossary
import com.yonatankarp.reroll.importer.library.LibrarySection
import com.yonatankarp.reroll.importer.library.SectionRecord
import com.yonatankarp.reroll.importer.library.buildLibrary
import com.yonatankarp.reroll.importer.library.libraryHtml
import com.yonatankarp.reroll.importer.library.recordLibrary
import com.yonatankarp.reroll.importer.library.writeLibrary
import com.yonatankarp.reroll.importer.model.LlamaClient
import com.yonatankarp.reroll.importer.model.ModelClient
import com.yonatankarp.reroll.importer.model.ModelFailure
import com.yonatankarp.reroll.importer.picture.CwebpCodec
import com.yonatankarp.reroll.importer.picture.PictureCodec
import com.yonatankarp.reroll.importer.picture.convertBooks
import com.yonatankarp.reroll.importer.picture.gigabytes
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readJsonValue
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.importer.yaml.rewriteEntry
import com.yonatankarp.reroll.installed.dndCheck
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.yaml.check.PackFinding
import com.yonatankarp.reroll.yaml.plugin.Folders
import java.io.File

/**
 * The importer's command line: `<command> [--books <folder>] …`, the books folder being `books` under the folder it is
 * run from unless named; a file named by `--input` is read from the folder it is run from. It exits 2, saying how it is used,
 * when no command or one it does not know is named, an option it does not know or one with no value is given, or a
 * command lacks what it needs.
 */
class ImportCommandLine(
    private val out: Appendable,
    private val err: Appendable,
    private val codec: PictureCodec = CwebpCodec(),
    private val checkPack: (books: File) -> List<String> = ::dndIssues,
    private val model: (server: String, allowRemote: Boolean) -> ModelClient = ::LlamaClient,
    private val clock: () -> Long = System::nanoTime,
) {
    /** Runs [args], telling what it did on [out] and what went wrong on [err], and gives the exit code. */
    fun run(args: List<String>): Int {
        val invocation = invocationOf(args) ?: return usage()
        return when (invocation.command) {
            ImportCommand.Library -> library(invocation)
            ImportCommand.Srd -> srd(invocation)
            ImportCommand.Approve -> approve(invocation)
            ImportCommand.Webp -> webp(invocation)
            ImportCommand.Extract -> extract(invocation)
            ImportCommand.Parse -> parse(invocation)
            ImportCommand.Split -> split(invocation)
            ImportCommand.Draft -> draft(invocation)
            ImportCommand.Glossary -> glossary(invocation)
            ImportCommand.Eval -> eval(invocation)
            ImportCommand.World -> world(invocation)
        }
    }

    // Entries code reads whole from a book's page, written as drafts beside the ids of the rules the book requires, and
    // a monster's spells and light gear's light read from those rules.
    private fun parse(invocation: Invocation): Int {
        val options = invocation.options
        val plugin = options["plugin"]
        val folder = options["kind"]
        val requires = requiredOf(options)
        if (options["system"] != DND || plugin == null || folder == null || !PLUGIN_ID.matches(plugin) || requires == null) return usage()
        if (folder !in PARSED_FOLDERS) {
            err.appendLine("System $DND can't parse \"$folder\" yet")
            return 2
        }
        val rules = when (val read = readRules(invocation.books, requires, PluginId.parse(plugin))) {
            is RequiredRules.Read -> read
            is RequiredRules.Refused -> return refused(read.issues)
        }
        val ids = rules.ids
        val html = when (val input = readInput(invocation)) {
            is Input.Read -> input.html
            is Input.Refused -> return input.code
        }
        val spells = RulesSpells(ids, rules::written)
        val system = DndImportSystem(ids.map(ContentId::toString), spells, RulesLights(ids, rules::written))
        val summary = importParsed(invocation.books, system, plugin, folder, html)
        spells.kept.forEach { err.appendLine("[$plugin] $it") }
        out.appendLine("Written: ${summary.written}")
        out.appendLine("Invalid: ${summary.invalid.joinToString(", ").ifEmpty { "none" }}")
        out.appendLine("Duplicates: ${summary.duplicates.size}")
        out.appendLine("Abilities not automated: ${summary.notAutomated}")
        return 0
    }

    // Why the rules a book requires cannot be read, each reason on a line of its own.
    private fun refused(reasons: List<Issue>): Int {
        reasons.forEach { err.appendLine("$it") }
        return 1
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
        val older = invocation.options["from"]
        if (id == null || (input == null) == (older == null) || !PLUGIN_ID.matches(id)) return usage()
        val folder = invocation.books.resolve("library").resolve(id)
        if (older != null) {
            val record = recordLibrary(folder, id, File(older))
            out.appendLine("$id: ${record.ids.ids.size} section ids, ${record.ids.aliases.size} aliases")
            tellUnaliased(id, record)
            return 0
        }
        input ?: return usage()
        val systemKind = if (invocation.options["system"] == DND) ::libraryKindOf else { _: String -> null }
        val library = buildLibrary(File(input).readText(), systemKind)
        tellUnaliased(id, writeLibrary(folder, id, library))
        val kinds = library.entries.groupingBy { it.kind.word }.eachCount()
        val words = library.entries.sumOf { it.words }
        val counted = kinds.entries.joinToString(",", "{", "}") { (kind, count) -> "\"$kind\":$count" }
        out.appendLine("$id: ${library.entries.size} sections, $words words $counted")
        return 0
    }

    // The SRD 5.2.1's library, from the text of its chapters, with its licence.
    private fun srd(invocation: Invocation): Int {
        val input = File(invocation.options["input"] ?: "sources/srd52/text")
        val output = File(invocation.options["output"] ?: "plugins/rules/srd52/library")
        val missing = SrdChapter.entries.map { input.resolve(it.file) }.filterNot(File::isFile)
        if (missing.isNotEmpty()) {
            missing.forEach { err.appendLine("No SRD chapter at ${it.path}") }
            return 1
        }
        val library = srdLibrary { input.resolve(it).readText() }
        tellUnaliased(SRD, writeLibrary(output, SRD, library, SRD_LICENCE))
        out.appendLine("$SRD: ${library.entries.size} sections, ${library.entries.sumOf { it.words }} words")
        return 0
    }

    // An old section the save matched to no heading gets no alias, so a link to it is refused; one whose id another
    // heading now has reads that heading. Each is named for a hand check.
    private fun tellUnaliased(id: String, record: SectionRecord) {
        record.unmatched.forEach { err.appendLine("$id: section $id/$it matched no heading, given no alias") }
        record.reused.forEach { err.appendLine("$id: section $id/$it moved, but its id now names another heading") }
    }

    // Drafts never load in the game: approving copies them where the rules are read, merging with any hand edits.
    private fun approve(invocation: Invocation): Int {
        val options = invocation.options
        val plugin = options["plugin"]
        val folder = options["kind"]
        val slugs = if ("all" in invocation.flags) null else options["slugs"]?.split(",")
        val requires = requiredOf(options)
        if (options["system"] != DND || folder == null || plugin == null || requires == null || ("all" !in invocation.flags && slugs == null)) return usage()
        val base = options["base"]?.let(::File)
        val dryRun = "dry-run" in invocation.flags
        val request = ApproveRequest(
            invocation.books, DND, plugin, folder, slugs, requires.map(PluginId::value),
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
        if (dryRun) return 0
        val issues = checkPack(invocation.books)
        issues.forEach { err.appendLine(it) }
        out.appendLine("check-pack: ${issues.size} issues")
        return if (issues.isEmpty()) 0 else 1
    }

    // A book's spells as the plain text they are split and drafted from.
    private fun extract(invocation: Invocation): Int {
        val output = invocation.options["output"]
        if (invocation.options["system"] != DND || invocation.options["kind"] == null || output == null) return usage()
        val html = when (val input = readInput(invocation)) {
            is Input.Read -> input.html
            is Input.Refused -> return input.code
        }
        writeWhole(File(output), spellTextFromHtml(html))
        out.appendLine("Wrote $output")
        return 0
    }

    // A book's spell text cut into its spells, telling how many, how many could not be read, how many repeat a slug met
    // before (left out), and their names.
    private fun split(invocation: Invocation): Int {
        val folder = invocation.options["kind"]
        if (invocation.options["system"] != DND || folder == null) return usage()
        if (folder != SPELLS) {
            err.appendLine("System $DND can't import \"$folder\" yet")
            return 2
        }
        val text = when (val input = readInput(invocation)) {
            is Input.Read -> input.html
            is Input.Refused -> return input.code
        }
        val split = splitSource(SpellImportKind, text)
        out.appendLine("Found ${split.sources.size} entries.")
        out.appendLine("Unreadable: ${split.sources.count { it.problem != null }}. Duplicates: ${split.duplicates.size}.")
        out.appendLine(split.sources.joinToString(", ") { it.name })
        return 0
    }

    // A book's spell text drafted with the encodings written ahead of time, by slug, beside the rules the book
    // requires, whose reviewed spells lend their mechanics to a spell with the same text, or with none the model at
    // `--server` asked for each; or, under `--check`, those encodings checked as drafting reads them, writing nothing.
    // Under `--no-own-reuse` the book's own rules lend no spell, so each is drafted from its print alone, while the
    // book's own ids are still looked up, its classes among them.
    private fun draft(invocation: Invocation): Int {
        val options = invocation.options
        val plugin = options["plugin"]
        val folder = options["kind"]
        val requires = requiredOf(options)
        if (options["system"] != DND || plugin == null || folder == null || !PLUGIN_ID.matches(plugin) || requires == null) return usage()
        val encodingsFile = options["encodings"]
        if (encodingsFile == null && "check" in invocation.flags) return usage()
        if (folder != SPELLS) {
            err.appendLine("System $DND can't import \"$folder\" yet")
            return 2
        }
        val encodings = when (val read = readEncodings(encodingsFile)) {
            is Encodings.Read -> read.encodings
            is Encodings.Refused -> return 1
        }
        if ("check" in invocation.flags) {
            val text = when (val input = readInput(invocation)) {
                is Input.Read -> input.html
                is Input.Refused -> return input.code
            }
            val report = checkEncodings(plugin, checkNotNull(encodings), text, invocation.books.resolve("rules/$plugin/$SPELLS"), "show" in invocation.flags)
            report.lines.forEach { out.appendLine(it) }
            return if (report.problems == 0) 0 else 1
        }
        val rules = when (val read = readRules(invocation.books, requires, PluginId.parse(plugin))) {
            is RequiredRules.Read -> read
            is RequiredRules.Refused -> return refused(read.issues)
        }
        val ids = rules.ids
        val own = PluginId.parse(plugin).takeIf { "no-own-reuse" in invocation.flags }
        val client = try {
            model(checkNotNull(options["server"]), "allow-remote" in invocation.flags)
        } catch (refused: IllegalArgumentException) {
            err.appendLine(refused.message)
            return 1
        }
        val text = when (val input = readInput(invocation)) {
            is Input.Read -> input.html
            is Input.Refused -> return input.code
        }
        val request = SourceRequest(
            invocation.books, DndImportSystem(emptyList(), null), plugin, folder, text, ids.map(ContentId::toString),
            // A reviewed spell as the schema the first drafts were written against reads it, defaults filled.
            contentOf = { id -> ContentId.parse(id)?.takeIf { it.plugin != own }?.let(rules::written)?.let { OldSpellSchema.readPrinting(it) ?: valueOf(it) } },
            encodings = encodings?.entries?.toMap(),
            client = client,
            onProgress = { done, total -> out.append("\rEntry $done of $total") },
        )
        val summary = try {
            importSource(request)
        } catch (failure: ModelFailure) {
            out.appendLine()
            err.appendLine(failure.message)
            return 1
        }
        out.appendLine()
        out.appendLine("With mechanics: ${summary.encoded}")
        out.appendLine("Reused from reviewed entries: ${summary.reused}")
        out.appendLine("Text only: ${summary.textOnly}")
        out.appendLine("Already done: ${summary.skippedAlreadyDone}")
        out.appendLine("Unreadable: ${summary.unparsed.size}")
        out.appendLine("Invalid: ${summary.invalid.size}")
        out.appendLine("Duplicates: ${summary.duplicates.size}")
        out.appendLine("Report: ${invocation.books.path}/import/$plugin/$folder/report.md (keep this private, as it quotes your book)")
        return 0
    }

    // How well the model drafts a spell text: the spells the rules encode by hand and a sample of the others (every spell
    // under `--all`) drafted by the model at `--server`, under `<output>/verified-drafts`, with no reviewed spell lent,
    // and `<output>/report.md` comparing each spell encoded by hand with its draft, field by field.
    private fun eval(invocation: Invocation): Int {
        val options = invocation.options
        val requires = PluginId.parse(checkNotNull(options["requires"]))
        val sample = (options["sample"] ?: "$EVAL_SAMPLE").toIntOrNull()?.takeIf { it >= 0 }
        if (requires == null || sample == null) return usage()
        val output = File(options["output"] ?: EVAL_OUTPUT)
        val input = options["input"] ?: output.resolve("srd-spells.txt").path
        val text = try {
            File(input).readText()
        } catch (_: java.io.IOException) {
            err.appendLine("Can't read $input")
            return 1
        }
        val rules = when (val read = readRules(invocation.books, listOf(requires))) {
            is RequiredRules.Read -> read
            is RequiredRules.Refused -> return refused(read.issues)
        }
        val ids = rules.ids
        val handEncoded = HAND_ENCODED.map { slug ->
            val id = ContentId.parse("$requires:spell/$slug")
            val spell = id?.let(rules::written) ?: return refused(listOf(Issue(requires.value, null, "no spell $requires:spell/$slug to compare with")))
            slug to (OldSpellSchema.readPrinting(spell) ?: valueOf(spell))
        }
        val client = try {
            model(checkNotNull(options["server"]), "allow-remote" in invocation.flags)
        } catch (refused: IllegalArgumentException) {
            err.appendLine(refused.message)
            return 1
        }
        val split = splitSource(SpellImportKind, text)
        val sampled = sampleOf(split.sources, sample, SeededDice(RngState.fromSeed(EVAL_SEED)))
        val everything = "all" in invocation.flags
        val selected = if (everything) split.sources.map { it.slug }.toSet() else (HAND_ENCODED + sampled).toSet()
        val drafts = output.resolve("verified-drafts")
        val started = clock()
        val summary = try {
            importSource(
                SourceRequest(
                    invocation.books, DndImportSystem(emptyList(), null), EVAL_PLUGIN, SPELLS, text, ids.map(ContentId::toString),
                    contentOf = { null }, encodings = null, client = client,
                    onProgress = { done, total -> out.appendLine("Entry $done of $total") },
                    drafts = drafts, only = { it.slug in selected },
                ),
            )
        } catch (failure: ModelFailure) {
            err.appendLine(failure.message)
            return 1
        }
        val seconds = (clock() - started) / NANOS_IN_A_SECOND
        val draftOf = { slug: String ->
            drafts.resolve("$EVAL_PLUGIN/$SPELLS/$slug.yaml").takeIf { it.isFile }?.let { readYamlValue(it.readText()) as? Value.Mapping }
        }
        val listed = if (everything) selected.toList() else sampled
        writeWhole(output.resolve("report.md"), evalReport(EvalRun(split, summary, seconds, handEncoded, draftOf, listed)))
        out.appendLine("Report: ${output.path}/report.md (${fixed(seconds, 0)}s)")
        return 0
    }

    // The encodings written ahead of time in [file], by slug: none where no file is named, refused where it cannot be
    // read, is not JSON or holds no map of slugs.
    private fun readEncodings(file: String?): Encodings {
        if (file == null) return Encodings.Read(null)
        val encodings = try {
            readJsonValue(File(file).readText()) as? Value.Mapping
        } catch (_: java.io.IOException) {
            err.appendLine("Can't read $file")
            return Encodings.Refused
        } catch (problem: IllegalArgumentException) {
            err.appendLine("$file: ${problem.message}")
            return Encodings.Refused
        }
        if (encodings == null) err.appendLine("$file holds no encodings by slug")
        return encodings?.let(Encodings::Read) ?: Encodings.Refused
    }

    private sealed interface Encodings {
        class Read(val encodings: Value.Mapping?) : Encodings

        data object Refused : Encodings
    }

    private sealed interface Input {
        class Read(val html: String) : Input

        class Refused(val code: Int) : Input
    }

    // The page a command reads: a library's book made again from its files where `--library` names one (for a book
    // whose saved page is gone), else the file `--input` names.
    private fun readInput(invocation: Invocation): Input {
        val book = invocation.options["library"]?.takeIf { PLUGIN_ID.matches(it) }
        if (book != null) {
            val root = invocation.books.resolve("library/$book")
            return try {
                val index = readYamlValue(root.resolve("index.json").readText()) as? Value.Mapping
                val entries = (index?.get("entries") as? Value.Sequence)?.items.orEmpty().filterIsInstance<Value.Mapping>()
                val sections = entries.map { entry ->
                    LibrarySection(root.resolve((entry["file"] as? Value.Text)?.text.orEmpty()).readText(), (entry["anchor"] as? Value.Text)?.text.orEmpty())
                }
                Input.Read(libraryHtml((index?.get("title") as? Value.Text)?.text.orEmpty(), sections))
            } catch (_: java.io.IOException) {
                err.appendLine("Can't read the library $root")
                Input.Refused(1)
            }
        }
        val input = invocation.options["input"] ?: return Input.Refused(usage())
        return try {
            Input.Read(File(input).readText())
        } catch (_: java.io.IOException) {
            err.appendLine("Can't read $input")
            Input.Refused(1)
        }
    }

    // The books' pictures as WebP, battle maps cropped to the part their fights use.
    // Which book's entity explains each of D&D's rules terms, from the books' glossary entities.
    private fun glossary(invocation: Invocation): Int {
        val terms = GLOSSARY_TERMS.map { GlossaryTerm(it.id, it.entity, it.books) }
        out.appendLine(writeGlossary(invocation.books, DND, terms, GLOSSARY_BOOKS, GLOSSARY_KINDS.keys))
        return 0
    }

    // The world step: lore, rulings, the glossary's and the other text kinds drafted from the books' libraries, with
    // their indexes of links, kinds and rulings. Without the shipped rules beside the books, whose entries the books'
    // headings and rulings are linked to, it would write indexes that silently lack them, so it writes nothing.
    private fun world(invocation: Invocation): Int {
        val shipped = invocation.books.absoluteFile.resolveSibling("plugins/rules/$SRD/plugin.yaml")
        if (!shipped.isFile) {
            err.appendLine("Can't find the shipped rules at $shipped: the world step needs the plugins folder beside the books folder")
            return 1
        }
        out.appendLine(writeWorld(invocation.books) { err.appendLine(it) })
        return 0
    }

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
private const val SRD_LICENCE = "CC BY 4.0"

// What the installed game's check finds broken in the plugins beside the [books] folder and in it, each as a line.
private fun dndIssues(books: File): List<String> {
    val folder = books.absoluteFile
    return dndCheck(folder.parentFile.toPath(), listOf("plugins", folder.name))
        .findings.filterIsInstance<PackFinding.Broken>().map { "${it.issue}" }
}

// The rules the [books] folder's book requires, read from the plugins beside it and in it, each of [plugins] with every
// plugin it requires, and first the book's [own] plugin, read once if named too, and left out unnamed while it is not
// installed yet. The roots are the books folder's parent's, never RE_ROLL_ROOTS', as approve's check reads them.
private fun readRules(books: File, plugins: List<PluginId>, own: PluginId? = null): RequiredRules {
    val folder = books.absoluteFile
    val reads = (listOfNotNull(own) + plugins).distinct().map { it to RulesRead.of(Folders(folder.parentFile.toPath()), listOf("plugins", folder.name), it) }
    // Before its first import a book's plugin is not installed: then it alone is missing.
    val notYet = reads.filter { (plugin, read) ->
        plugin == own && plugin !in plugins && read is RulesRead.Unchosen && read.findings == listOf(Selection.Finding.Missing(plugin, plugin))
    }
    return RequiredRules.of((reads - notYet).map { it.second }, own)
}

// The rules plugins `--requires` names, comma-separated, in their order; null where one is not a plugin id or one is
// named twice.
private fun requiredOf(options: Map<String, String>): List<PluginId>? =
    options.getValue("requires").split(",").map { PluginId.parse(it) ?: return null }.takeIf { it.distinct() == it }

// The content folders parse reads a page into.
private val PARSED_FOLDERS = DndImportSystem(emptyList(), null).parsers.keys

// Where an evaluation writes, the plugin its drafts are made for, how many spells it samples and the seed it samples
// them by.
private const val EVAL_OUTPUT = "out/import-eval"
private const val EVAL_PLUGIN = "srd-eval"
private const val EVAL_SAMPLE = 25
private const val EVAL_SEED = "import-eval"
private const val NANOS_IN_A_SECOND = 1e9

private val PLUGIN_ID = Regex("[a-z0-9][a-z0-9-]*")

// The options each command may take, and the defaults of those that have one.
private val OPTIONS = setOf(
    "books", "plugin", "kind", "input", "library", "system", "requires", "slugs", "server", "encodings", "output", "base",
    "sample", "from",
)
private val FLAGS = setOf("all", "allow-remote", "dry-run", "check", "show", "no-own-reuse")
private val OPTION_DEFAULTS = mapOf("system" to DND, "requires" to "srd52", "server" to "http://127.0.0.1:8181")

private val USAGE = "Usage: import <command> [--books <folder>] …\n" +
    ImportCommand.entries.joinToString("\n") { "  ${it.word} ${it.arguments}".trimEnd() }

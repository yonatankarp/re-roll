package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndPredicate
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.yaml.adventure.StoryFiles
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.readContent
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.scanPlugins
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.CopyActionResult
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.copyToRecursively
import kotlin.io.path.createDirectories
import kotlin.io.path.createParentDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** The SRD 5.2 as it ships, the repository's `plugins/rules/srd52`. */
internal val SRD52: Path =
    Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" }).resolve("plugins/rules/srd52")

@OptIn(ExperimentalPathApi::class)
private val scratch: Path = createTempDirectory("dnd-files").also { folder ->
    Runtime.getRuntime().addShutdownHook(Thread { folder.deleteRecursively() })
}

/** The folder of the adventure a, which requires the SRD. */
private const val A = "plugins/adventures/a"

private val ADVENTURE = mapOf(
    "plugin.yaml" to "id: a\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
        "requires:\n  - { plugin: srd52, version: ^1 }\ndistribution: shipped\n",
    "adventure.yaml" to "title: T\nstartScene: start\n",
    "scenes.yaml" to "- { id: start, text: S }\n",
)

/** D&D's definition, which says which folders hold its content. */
private val DEFINITION = when (val rulebook = Rulebook.of(listOf(SRD_FIGHTER), emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptyMap())) {
    is Rulebook.Result.Built -> DndSystem(rulebook.rulebook).definition
    is Rulebook.Result.Refused -> error("Refused: ${rulebook.findings}")
}

/** What a run of D&D reads: its library, and its adventures. */
typealias DndContent = Content<DndEntry, DndEffect, DndPredicate, DndCheck, DndEncounter>

/** A storage holding the SRD 5.2 as it ships, beside the adventure a, which requires it, with [files] by their path in its folder. */
@OptIn(ExperimentalPathApi::class)
fun aShelf(files: Map<String, String> = emptyMap()): Path {
    val storage = Files.createTempDirectory(scratch, "storage").toRealPath()
    // Its book library is no content, and copying its many files for every test would slow them all.
    SRD52.copyToRecursively(storage.resolve("plugins/rules/srd52").createParentDirectories(), followLinks = false) { source, target ->
        if (source == SRD52.resolve("library")) CopyActionResult.SKIP_SUBTREE
        else source.copyToIgnoringExistingDirectory(target, followLinks = false)
    }
    for ((name, text) in ADVENTURE + files) {
        val file = storage.resolve("$A/$name")
        file.parent.createDirectories()
        file.writeText(text)
    }
    return storage
}

/** What a run of the [adventure] reads under D&D from this storage, its story's parts through [story]. */
fun Path.content(
    story: StoryFiles<DndEffect, DndPredicate, DndCheck, DndEncounter> = DndFiles,
    adventure: String = "a",
): DndContent {
    val catalog = scanPlugins(Folders(this), listOf("plugins"))
    return when (val selection = Selection.of(catalog.installed, PluginId.of(adventure), listOf(DEFINITION))) {
        is Selection.Selected -> readContent(Folders(this), catalog, selection, RecordedEntries, story)
        is Selection.Refused -> error("Refused: ${selection.findings}")
    }
}

/** The ids of the entries the SRD 5.2 ships in [folder], in the order its files and their items are written. */
fun shippedIds(folder: String): List<ContentId> =
    SRD52.resolve(folder).listDirectoryEntries("*.yaml").sortedBy { it.name }.flatMap { file ->
        ID.findAll(file.readText()).map { requireNotNull(ContentId.parse(it.groupValues[1])) }.toList()
    }

// An entry's own id: the only id written under the key `id` in the SRD's files.
private val ID = Regex("""\bid:\s*"?(srd52:[a-z-]+/[a-z0-9-]+)""")

/** What a run of the adventure a reads of the SRD 5.2 as it ships, read once. */
val shippedContent by lazy {
    when (val read = aShelf().content()) {
        is Content.Read -> read
        is Content.Refused -> error("Refused: ${read.issues}")
    }
}

/** The library of the SRD 5.2 as it ships, read once. */
val shippedLibrary by lazy { shippedContent.library }

/** The entry the SRD 5.2 ships under [id], as D&D reads it. */
inline fun <reified T : DndEntry> shipped(id: String): T =
    listOfNotNull(shippedLibrary.entry(requireNotNull(ContentId.parse(id)))).filterIsInstance<T>().single()

/** What the author of the adventure a is told of its [file], whose items are [items], one a line. */
fun toldOf(file: String, vararg items: String): List<String> {
    val storage = aShelf(mapOf(file to items.joinToString("") { "- $it\n" }))
    return when (val read = storage.content()) {
        is Content.Read -> emptyList()
        is Content.Refused -> read.issues.map { it.message }
    }
}

/** The entry under [id] of the adventure a's [file], whose items are [items], one a line, as D&D reads it. */
inline fun <reified T : DndEntry> readOf(file: String, id: String, vararg items: String): T {
    val storage = aShelf(mapOf(file to items.joinToString("") { "- $it\n" }))
    return when (val read = storage.content()) {
        is Content.Read -> listOfNotNull(read.library.entry(requireNotNull(ContentId.parse(id)))).filterIsInstance<T>().single()
        is Content.Refused -> error("Refused: ${read.issues}")
    }
}

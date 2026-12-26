package com.yonatankarp.reroll.importer.library

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.yaml.library.Heading
import com.yonatankarp.reroll.yaml.library.SectionIds
import com.yonatankarp.reroll.yaml.library.headingsOf
import java.io.File

/**
 * Writes [library] as plugin [plugin]'s library in [folder], replacing the section files and index the folder held: each
 * section's file, `index.json` with the plugin, the title, the [licence] its text is shared under where it says one and
 * every entry, and the record of its section ids, each id the folder held that no heading has now aliased to the heading
 * it became. The files other steps write there (the world step's `kinds.json`, `links.json` and `rulings.json`) are kept.
 * Gives that record with what it could not alias.
 */
fun writeLibrary(folder: File, plugin: String, library: Library, licence: String? = null): SectionRecord {
    val before = headingsIn(folder, plugin)
    val earlier = recordIn(folder)
    // Only what this step writes goes: a re-save must not drop the world step's indexes (#276).
    folder.listFiles { file -> file.isFile && (file.name.endsWith(".md") || file.name == "index.json") }.orEmpty().forEach { it.delete() }
    folder.mkdirs()
    library.files.forEach { (name, text) -> folder.resolve(name).writeText(text) }
    val entries = library.entries.map { entry ->
        Value.Mapping(
            listOf(
                "path" to Value.Sequence(entry.path.map(Value::Text)),
                "anchor" to Value.Text(entry.anchor),
                "file" to Value.Text(entry.file),
                "words" to Value.Number(entry.words.toDouble()),
                "kind" to Value.Text(entry.kind.word),
            ),
        )
    }
    val index = Value.Mapping(
        listOfNotNull(
            "plugin" to Value.Text(plugin),
            "title" to Value.Text(library.title),
            licence?.let { "licence" to Value.Text(it) },
            "entries" to Value.Sequence(entries),
        ),
    )
    folder.resolve("index.json").writeText(jsonText(index) + "\n")
    return sectionIds(before, earlier, headingsIn(folder, plugin)).also { writeRecord(folder, it.ids) }
}

/**
 * Writes the record of section ids of plugin [plugin]'s library in [folder] against an older copy of it in [older]: each
 * id the older copy held, or its record led from, that no heading has now aliased to the heading it became.
 */
fun recordLibrary(folder: File, plugin: String, older: File): SectionRecord =
    sectionIds(headingsIn(older, plugin), recordIn(older), headingsIn(folder, plugin)).also { writeRecord(folder, it.ids) }

private fun writeRecord(folder: File, record: SectionIds) {
    val aliases = Value.Mapping(record.aliases.map { (from, to) -> from to Value.Text(to) })
    val written = Value.Mapping(listOf("ids" to Value.Sequence(record.ids.map(Value::Text)), "aliases" to aliases))
    folder.resolve(SectionIds.FILE).writeText(jsonText(written) + "\n")
}

// The headings of the library in [folder], its files in code-point order, or none where it has none.
private fun headingsIn(folder: File, plugin: String): List<Heading> =
    folder.listFiles { file -> file.isFile && file.name.endsWith(".md") }.orEmpty().sortedBy { it.name }
        .flatMap { headingsOf(plugin, it.name, it.readText()) }

// The record in [folder], or null where it has none. A damaged one stops the save, which would lose its aliases.
private fun recordIn(folder: File): SectionIds? {
    val file = folder.resolve(SectionIds.FILE).takeIf { it.isFile } ?: return null
    return SectionIds.of(file.readText()) ?: error("$file is no record of section ids")
}

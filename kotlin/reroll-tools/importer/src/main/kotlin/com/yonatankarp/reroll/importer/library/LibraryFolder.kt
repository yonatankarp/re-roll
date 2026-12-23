package com.yonatankarp.reroll.importer.library

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import java.io.File

/**
 * Writes [library] as plugin [plugin]'s library in [folder], replacing what the folder held: each section's file, and
 * `index.json` with the plugin, the title, the [licence] its text is shared under where it says one, and every entry.
 */
fun writeLibrary(folder: File, plugin: String, library: Library, licence: String? = null) {
    folder.deleteRecursively()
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
}

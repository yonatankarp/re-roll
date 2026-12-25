package com.yonatankarp.reroll.yaml.library

import com.yonatankarp.reroll.application.port.input.library.RulingRef
import com.yonatankarp.reroll.application.port.output.RulingsSource
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.YamlDocument
import java.io.IOException
import java.nio.file.InvalidPathException
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readText

/** The rulings of the installed books, each in its folder of [books], by book id. */
class FolderRulingsSource(private val books: () -> Map<String, Path>) : RulingsSource {
    override fun rulingMaps(): List<Map<String, List<RulingRef>>> = books().values.map(::rulingsIn)

    override suspend fun section(book: String, file: String): String? {
        val folder = books()[book]?.toAbsolutePath()?.normalize() ?: return null
        val path = try {
            folder.resolve(file).normalize()
        } catch (_: InvalidPathException) {
            return null
        }
        if (!path.startsWith(folder)) return null
        if (path.exists()) return read(path)
        // A file an earlier save had: read where the book's record of its section ids says it is now.
        val record = folder.resolve(SectionIds.FILE).takeIf { it.exists() }?.let(::read)?.let(SectionIds::of) ?: return null
        val moved = record.resolve(file.removeSuffix(".md"))?.substringBefore('#') ?: return null
        return folder.resolve("$moved.md").normalize().takeIf { it.startsWith(folder) }?.let(::read)
    }

    // A damaged rulings file is no rulings for its book, never a refusal of the others.
    private fun rulingsIn(folder: Path): Map<String, List<RulingRef>> {
        val text = folder.resolve("rulings.json").takeIf { it.exists() }?.let(::read) ?: return emptyMap()
        val root = (YamlDocument.of(text) as? YamlDocument.Read)?.yaml as? Yaml.Mapping
        val rulings = root?.get("rulings") as? Yaml.Mapping ?: return emptyMap()
        return rulings.entries.associate { (section, refs) -> section to (refs as? Yaml.Sequence)?.items.orEmpty().mapNotNull(::ref) }
    }

    private fun ref(entry: Yaml): RulingRef? {
        val fields = entry as? Yaml.Mapping ?: return null
        val book = (fields["book"] as? Yaml.Text)?.text ?: return null
        val file = (fields["file"] as? Yaml.Text)?.text ?: return null
        val heading = (fields["heading"] as? Yaml.Text)?.text ?: return null
        return RulingRef(book, file, heading)
    }

    private fun read(path: Path): String? = try {
        path.readText()
    } catch (_: IOException) {
        null
    }
}

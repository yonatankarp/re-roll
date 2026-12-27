package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text
import com.yonatankarp.reroll.yaml.plugin.yamlAt
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name

/** A picture of the books named by its path from the storage, as a lookup's card back or a row's art: the books keep their art outside plugins. */
private val BOOK_PICTURE = Regex("""^books/assets/\S+\.(png|jpe?g|webp|gif)$""", RegexOption.IGNORE_CASE)

/**
 * Each picture of the books that one of the own entries of the plugin [id], at [root] holding [files], in its content
 * [folders] names and the storage does not hold, whatever the key it is written under.
 */
internal fun bookPicturesOf(storage: Folders, id: PluginId, root: String, files: List<String>, folders: Set<String>): List<PackFinding> {
    val listed = mutableMapOf<String, Set<String>>()
    fun holds(picture: String): Boolean {
        val folder = picture.substringBeforeLast('/')
        val names = listed.getOrPut(folder) {
            val (found, inside) = storage.locate(folder)
            val real = found.normalize()
            if (!real.startsWith(inside.normalize()) || !real.isDirectory()) emptySet()
            else real.listDirectoryEntries().map { it.name }.toSet()
        }
        return picture.substringAfterLast('/') in names
    }
    return files.filter { it.substringBefore('/', "") in folders && it.endsWith(".yaml") }.flatMap { file ->
        yamlAt(storage, "$root/$file")?.sequence().orEmpty().flatMap { item ->
            val entry = item.mapping()?.get("id")?.text()?.takeIf { it.startsWith("$id:") }
            if (entry == null) emptyList()
            else picturesIn(item).distinct().filterNot(::holds).map { PackFinding.BookPictureMissing(id, entry, it) }
        }
    }
}

// Every text under [value] that names a picture of the books.
private fun picturesIn(value: Yaml): List<String> = when (value) {
    is Yaml.Text -> listOf(value.text).filter { BOOK_PICTURE.matches(it) }
    is Yaml.Mapping -> value.entries.flatMap { picturesIn(it.second) }
    is Yaml.Sequence -> value.items.flatMap { picturesIn(it) }
    is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> emptyList()
}

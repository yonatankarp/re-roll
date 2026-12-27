package com.yonatankarp.reroll.notices

import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.readYaml
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText

private const val ADVENTURES = "plugins/adventures"

// What each narration folder holds beside its clips: the list of the scenes they read.
private const val INDEX = "index.yaml"

/** A recorded reading the game ships: its [file], from the repository, the [voice] it was read in and the [model] that read it. */
data class Clip(val file: String, val voice: String, val model: String)

/**
 * Every recorded reading in the [repository]'s shipped adventures, each file of an adventure's `narration` folder but
 * its index, in code-unit order of its path; the voice is the folder the file is kept in, and the model the one its
 * index lists it under. An Ogg clip made beside a listed `.mp3` of the same name is listed by the mp3's entry. A clip
 * its index does not list, or lists with no model, is refused.
 */
fun narrationClips(repository: Path): List<Clip> {
    val adventures = repository.resolve(ADVENTURES)
    if (!adventures.exists()) return emptyList()
    return adventures.listDirectoryEntries().map { it.resolve("narration") }.filter { it.isDirectory() }
        .flatMap { folder ->
            val models = modelsListed(repository, folder)
            Files.walk(folder).use { paths -> paths.toList() }.filter { it.isRegularFile() && !(it.parent == folder && it.name == INDEX) }
                .map { clip ->
                    val file = repository.relativize(clip).invariantSeparatorsPathString
                    val key = folder.relativize(clip).invariantSeparatorsPathString
                    val model = models[key] ?: models[key.removeSuffix(".ogg") + ".mp3"] ?: error("$file is not listed with its model in its $INDEX")
                    Clip(file, clip.parent.name, model)
                }
        }
        .sortedBy { it.file }
}

// Each clip the narration [folder]'s index lists that names its model, by its path in the folder; none with no index.
private fun modelsListed(repository: Path, folder: Path): Map<String, String> {
    val index = folder.resolve(INDEX)
    if (!index.exists()) return emptyMap()
    val name = repository.relativize(index).invariantSeparatorsPathString
    val read = readYaml(index.readText()) as? Yaml.Mapping ?: error("$name is not a map")
    val clips = read["clips"] as? Yaml.Mapping ?: return emptyMap()
    return clips.entries.mapNotNull { (key, entry) -> ((entry as? Yaml.Mapping)?.get("model") as? Yaml.Text)?.let { key to it.text } }.toMap()
}

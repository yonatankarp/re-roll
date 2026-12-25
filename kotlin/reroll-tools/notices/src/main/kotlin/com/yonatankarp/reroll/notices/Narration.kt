package com.yonatankarp.reroll.notices

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name

private const val ADVENTURES = "plugins/adventures"

// What each narration folder holds beside its clips: the list of the scenes they read.
private const val INDEX = "index.yaml"

/** A recorded reading the game ships: its [file], from the repository, and the [voice] it was read in. */
data class Clip(val file: String, val voice: String)

/**
 * Every recorded reading in the [repository]'s shipped adventures, each file of an adventure's `narration` folder but
 * its index, in code-unit order of its path; the voice is the folder the file is kept in.
 */
fun narrationClips(repository: Path): List<Clip> {
    val adventures = repository.resolve(ADVENTURES)
    if (!adventures.exists()) return emptyList()
    return adventures.listDirectoryEntries().map { it.resolve("narration") }.filter { it.isDirectory() }
        .flatMap { folder -> Files.walk(folder).use { paths -> paths.toList() }.filter { it.isRegularFile() && !(it.parent == folder && it.name == INDEX) } }
        .map { Clip(repository.relativize(it).invariantSeparatorsPathString, it.parent.name) }
        .sortedBy { it.file }
}

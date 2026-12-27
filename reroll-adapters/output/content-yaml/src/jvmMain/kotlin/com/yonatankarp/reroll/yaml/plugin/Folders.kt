package com.yonatankarp.reroll.yaml.plugin

import java.nio.file.Path

/**
 * Where content is read from: the folder [base], whose folders the roots are, but for the roots [placed] in a folder
 * of their own elsewhere, each by its name, as an installed game keeps the player's own content apart from what it
 * ships. A path of the content is a file of the folder its first name picks, and is read only inside that folder.
 */
class Folders(private val base: Path, private val placed: Map<String, Path> = emptyMap()) {
    /** The file [path] names, and the folder it must not leave. */
    internal fun locate(path: String): Located {
        val folder = placed[path.substringBefore('/')] ?: return Located(base.resolve(path), base)
        return Located(folder.resolve(path.substringAfter('/', "")), folder)
    }

    /** A [file] of the storage and the [folder] it is read inside. */
    internal data class Located(val file: Path, val folder: Path)
}

package com.yonatankarp.reroll.yaml.plugin

import kotlin.io.path.exists

/**
 * The [roots] of [storage] there are that lead outside the folder they are read in, as a link to a folder elsewhere
 * does: the scan reads no file whose real path leaves that folder, so nothing of theirs is listed. A root that is no
 * folder is not among them, nor any of a folder that is none, nor a root placed in a folder of its own.
 */
fun rootsOutside(storage: Folders, roots: List<String>): List<String> = roots.filter { root ->
    val (file, folder) = storage.locate(root)
    folder.exists() && file.exists() && !file.toRealPath().startsWith(folder.toRealPath())
}

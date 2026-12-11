package com.yonatankarp.reroll.installed

import java.nio.file.Path
import kotlin.io.path.exists

/**
 * The [roots] of [storage] there are that lead outside it, as a link to a folder elsewhere does: the scan reads no file
 * whose real path leaves the storage, so nothing of theirs is listed. A root that is no folder is not among them, nor any of a storage that is none.
 */
fun rootsOutside(storage: Path, roots: List<String>): List<String> {
    if (!storage.exists()) return emptyList()
    val inside = storage.toRealPath()
    return roots.filter { root -> storage.resolve(root).let { it.exists() && !it.toRealPath().startsWith(inside) } }
}

/** What is told of a [root] that leads outside the storage, and how to have it read. */
fun outsideNotice(root: String): String = "$root is a link outside this folder and is not read; clone it in instead (cp -c -R)"

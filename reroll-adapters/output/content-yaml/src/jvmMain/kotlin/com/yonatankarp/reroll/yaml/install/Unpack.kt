package com.yonatankarp.reroll.yaml.install

import java.io.ByteArrayInputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path
import java.util.zip.ZipInputStream
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.exists
import kotlin.io.path.outputStream

/** The hidden folder of the content folder each part is written in before it is put in place, which no scan reads. */
internal const val INSTALLING = ".installing"

/**
 * Unpacks the [parts] of [zip] into the content [folder]. Each part is written whole in a hidden folder first, and the
 * parts are put in place once all are written, so a zip that fails part way leaves what was there; a part already
 * there is replaced. Every file's path is checked again as it is written, so none lands outside its part, and a name
 * Windows reads as a drive or a stream, or a hidden one, is refused. Says why, when it refused a file.
 * shortcut: a failure while the parts are put in place can leave some new and some old; installing again mends it.
 */
@OptIn(ExperimentalPathApi::class)
internal fun unpack(zip: ByteArray, parts: List<Part>, folder: Path): Unpacked {
    val staging = folder.resolve(INSTALLING)
    staging.deleteRecursively()
    try {
        return unpack(zip, parts, folder, staging)
    } finally {
        staging.deleteRecursively()
    }
}

private fun unpack(zip: ByteArray, parts: List<Part>, folder: Path, staging: Path): Unpacked {
    val target = parts.flatMap { part -> part.files.map { (entry, path) -> entry to (part to path) } }.toMap()
    ZipInputStream(ByteArrayInputStream(zip)).use { entries ->
        while (true) {
            val entry = entries.nextEntry ?: break
            val (part, path) = target[entry.name] ?: continue
            val file = written(staging, part, path) ?: return Unpacked.Refused("${part.where}/$path isn't a file ${part.folder.word}/ may hold")
            file.parent.createDirectories()
            file.outputStream().use { entries.copyTo(it) }
        }
    }
    parts.forEach { putInPlace(it, staging, folder) }
    return Unpacked.Done
}

// Where the file at [path] of [part] is written under [staging], or null when its path could leave the part.
private fun written(staging: Path, part: Part, path: String): Path? {
    val home = staging.resolve(part.where)
    // The shared file is the part itself, so nothing may be written under its name.
    if (part.shared) return home.takeIf { path.isEmpty() }
    val plain = path.split('/').all { piece -> piece.isNotEmpty() && !piece.startsWith('.') && piece.none { it in UNSAFE } }
    val file = home.resolve(path).normalize()
    return file.takeIf { plain && it.startsWith(home) && it != home }
}

// A drive or stream on Windows, a folder there, or a name that is no file.
private const val UNSAFE = ":\\\u0000\n"

// Puts [part], written under [staging], in place in the content [folder], the copy there first moved aside under
// [staging], since a folder cannot be moved onto another on Windows, and put back if the new one cannot be moved in.
@OptIn(ExperimentalPathApi::class)
private fun putInPlace(part: Part, staging: Path, folder: Path) {
    val place = folder.resolve(part.where)
    val aside = staging.resolve(REPLACED).resolve(part.where)
    val replacing = place.exists(NOFOLLOW_LINKS)
    place.parent.createDirectories()
    if (replacing) {
        aside.parent.createDirectories()
        Files.move(place, aside)
    }
    try {
        Files.move(staging.resolve(part.where), place)
    } catch (failed: IOException) {
        if (replacing) Files.move(aside, place)
        throw failed
    }
}

// Where the copies replaced are moved aside to, in the staging folder, which is deleted once all are in place.
private const val REPLACED = ".replaced"

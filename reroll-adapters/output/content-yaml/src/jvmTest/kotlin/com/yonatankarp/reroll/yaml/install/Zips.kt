package com.yonatankarp.reroll.yaml.install

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** A zip of [files], each its name in the zip and what it holds, in that order. */
internal fun aZip(vararg files: Pair<String, String>): ByteArray {
    val bytes = ByteArrayOutputStream()
    ZipOutputStream(bytes).use { zip ->
        for ((name, text) in files) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(text.toByteArray())
            zip.closeEntry()
        }
    }
    return bytes.toByteArray()
}

/** The manifest of a plugin [id] of [kind] for D&D, as a book's or a player's plugin writes it. */
internal fun aManifest(id: String = "tale", kind: String = "adventure"): String =
    if (kind == "world") "id: $id\nkind: world\nversion: 1.0.0\nsdk: ^1\ndistribution: private\n"
    else "id: $id\nkind: $kind\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: private\n"

/** The adventure tale's manifest. */
internal val TALE = aManifest()

/** What a zip would install, by the parts' places and each part's files, from their names in the zip. */
internal fun planOf(zip: ByteArray, known: Map<String, String> = emptyMap()): Any {
    val listed = Listing.of(zip) as? Listing.Read ?: return "no listing"
    return when (val planned = planInstall(listed, known)) {
        is Planned.Refused -> planned.said
        is Planned.Ready -> planned.parts.map { it.where to it.files.toList() }
    }
}

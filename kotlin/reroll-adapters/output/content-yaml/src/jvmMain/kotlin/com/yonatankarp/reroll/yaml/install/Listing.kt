package com.yonatankarp.reroll.yaml.install

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.ZipInputStream

/** The most a zip may unpack to: four gibibytes. */
internal const val MOST_UNPACKED = 4L * 1024 * 1024 * 1024

/** The most a plugin's manifest in a zip may hold to be read. */
private const val MOST_MANIFEST = 1024 * 1024

private const val MANIFEST = "plugin.yaml"

/** What a zip holds, read through once, or why it cannot be. */
internal sealed interface Listing {
    /** No zip the game can read. */
    data object NotAZip : Listing

    /** More than it may unpack to, so it was not read to its end. */
    data object TooBig : Listing

    /**
     * Each file's name in the zip and the bytes it unpacks to, folders and all, in the order met; and the bytes of
     * each file that could be a plugin's manifest, by its name, but one larger than a manifest may be.
     */
    class Read(val sizes: Map<String, Long>, val manifests: Map<String, ByteArray>) : Listing

    companion object {
        /**
         * What [zip] holds, every file unpacked to count it, so a size the zip only claims is never trusted, and too
         * big once it unpacks to more than [most].
         */
        fun of(zip: ByteArray, most: Long = MOST_UNPACKED): Listing {
            if (!zip.startsWithAny(LOCAL_FILE, EMPTY_ZIP)) return NotAZip
            val sizes = linkedMapOf<String, Long>()
            val manifests = mutableMapOf<String, ByteArray>()
            var total = 0L
            val buffer = ByteArray(BUFFER)
            try {
                ZipInputStream(ByteArrayInputStream(zip)).use { entries ->
                    while (true) {
                        val entry = entries.nextEntry ?: break
                        val name = entry.name
                        val manifest = name.replace('\\', '/').let { it == MANIFEST || it.endsWith("/$MANIFEST") }
                        val kept = if (manifest) ByteArrayOutputStream() else null
                        var size = 0L
                        while (true) {
                            val read = entries.read(buffer)
                            if (read < 0) break
                            size += read
                            total += read
                            if (total > most) return TooBig
                            if (kept != null && kept.size() <= MOST_MANIFEST) kept.write(buffer, 0, read)
                        }
                        sizes[name] = size
                        if (kept != null && size <= MOST_MANIFEST) manifests[name] = kept.toByteArray()
                    }
                }
            } catch (_: IOException) {
                return NotAZip
            } catch (_: IllegalArgumentException) {
                // A name that is not UTF-8.
                return NotAZip
            }
            return Read(sizes, manifests)
        }
    }
}

private const val BUFFER = 64 * 1024

// A zip starts with its first file's header, or, holding nothing, with its directory's end.
private val LOCAL_FILE = byteArrayOf(0x50, 0x4b, 0x03, 0x04)
private val EMPTY_ZIP = byteArrayOf(0x50, 0x4b, 0x05, 0x06)

private fun ByteArray.startsWithAny(vararg heads: ByteArray): Boolean =
    heads.any { head -> size >= head.size && head.indices.all { this[it] == head[it] } }

package com.yonatankarp.reroll.json.store

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.SaveStore
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteIfExists
import kotlin.io.path.exists
import kotlin.io.path.readText

/**
 * Saves kept as files under [root]: a folder for each adventure, and in it a file for each save, named for the save's
 * name with every character but lower case letters, digits, `-` and `_` written as the `%xx` of its UTF-8 bytes, so no
 * two names share a file and none leads out of its folder. A save is replaced whole or not at all: its text is
 * written beside it and flushed to the disk first, then moved over it in one step.
 */
class FileSaveStore(private val root: Path) : SaveStore {
    override fun write(name: SaveName, text: SavedText) {
        val folder = root.resolve(name.adventure.toString()).createDirectories()
        inside(folder)
        val written = Files.createTempFile(folder, ".", ".tmp")
        try {
            FileChannel.open(written, StandardOpenOption.WRITE).use { file ->
                file.write(ByteBuffer.wrap(text.text.toByteArray(Charsets.UTF_8)))
                file.force(true)
            }
            Files.move(written, folder.resolve(file(name)), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            written.deleteIfExists()
        }
    }

    override fun read(name: SaveName): SavedText? {
        val folder = root.resolve(name.adventure.toString())
        if (!folder.exists()) return null
        inside(folder)
        return folder.resolve(file(name)).takeIf { it.exists() }?.let { SavedText(it.readText()) }
    }

    // A name never leads out of its folder, but a link can: a folder is used only where it really is under the root.
    private fun inside(folder: Path) {
        if (!folder.toRealPath().startsWith(root.toRealPath())) throw IOException("$folder leads out of $root")
    }

    private fun file(name: SaveName): String =
        name.name.toByteArray(Charsets.UTF_8).joinToString("", postfix = ".json") { byte ->
            val char = byte.toInt().toChar()
            if (char in 'a'..'z' || char in '0'..'9' || char == '-' || char == '_') "$char" else "%%%02x".format(byte)
        }
}

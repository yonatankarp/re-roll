package com.yonatankarp.reroll.json.store

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.Saved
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
 * two names share a file, even where file names are told apart neither by case nor by how an accent is written, and
 * none leads out of its folder. A name whose file name would pass what a file system holds is not kept. A save is
 * replaced whole or not at all: its text is written beside it and flushed to the disk first, then moved over it in
 * one step. A folder or a save that a link leads out of the root is neither written nor read.
 */
class FileSaveStore(private val root: Path) : SaveStore {
    override fun write(name: SaveName, text: SavedText): Saved {
        val file = file(name)
        if (file.length > LONGEST) return Saved.NameTooLong
        return try {
            val folder = root.resolve(name.adventure.toString()).createDirectories()
            inside(folder)
            replace(folder.resolve(file), text)
            Saved.Kept
        } catch (failed: IOException) {
            Saved.NotKept(failed.message.orEmpty())
        }
    }

    override fun read(name: SaveName): SaveStore.Read {
        val folder = root.resolve(name.adventure.toString())
        if (!folder.exists()) return SaveStore.Read.Missing
        return try {
            inside(folder)
            val file = folder.resolve(file(name)).takeIf { it.exists() } ?: return SaveStore.Read.Missing
            inside(file)
            SaveStore.Read.Found(SavedText(file.readText()))
        } catch (failed: IOException) {
            SaveStore.Read.NotRead(failed.message.orEmpty())
        }
    }

    private fun replace(file: Path, text: SavedText) {
        val written = Files.createTempFile(file.parent, ".", ".tmp")
        try {
            FileChannel.open(written, StandardOpenOption.WRITE).use { channel ->
                channel.write(ByteBuffer.wrap(text.text.toByteArray(Charsets.UTF_8)))
                channel.force(true)
            }
            Files.move(written, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            written.deleteIfExists()
        }
    }

    // A name never leads out of its folder, but a link can: a path is used only where it really is under the root.
    private fun inside(path: Path) {
        if (!path.toRealPath().startsWith(root.toRealPath())) throw IOException("$path leads out of $root")
    }

    // Every character of it is one byte, so its length is the bytes a file system counts.
    private fun file(name: SaveName): String =
        name.name.toByteArray(Charsets.UTF_8).joinToString("", postfix = ".json") { byte ->
            val char = byte.toInt().toChar()
            if (char in 'a'..'z' || char in '0'..'9' || char == '-' || char == '_') "$char" else "%%%02x".format(byte)
        }

    private companion object {
        /** The longest file name the common file systems hold, in bytes. */
        const val LONGEST = 255
    }
}

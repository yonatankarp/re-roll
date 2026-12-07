package com.yonatankarp.reroll.json.store

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.application.port.output.SaveStore
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.AccessDeniedException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteIfExists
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
            Saved.NotKept(said(failed))
        }
    }

    // Only a save that is not there is missing: a folder that cannot be searched or a link that leads to itself is a
    // save that is there and cannot be read. A name too long to be kept was never saved.
    override fun read(name: SaveName): SaveStore.Read {
        val file = file(name)
        if (file.length > LONGEST) return SaveStore.Read.Missing
        val folder = root.resolve(name.adventure.toString())
        return try {
            inside(folder)
            val save = folder.resolve(file)
            inside(save)
            SaveStore.Read.Found(SavedText(save.readText()))
        } catch (missing: NoSuchFileException) {
            SaveStore.Read.Missing
        } catch (failed: IOException) {
            SaveStore.Read.NotRead(said(failed))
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

    // The file system's words, which name the file but give no reason where it is permission or a file already
    // there: a folder of saves that is a link to no folder is there, as a file is.
    private fun said(failed: IOException): String {
        val reason = when (failed) {
            is AccessDeniedException -> "Permission denied"
            is FileAlreadyExistsException ->
                if (Files.isSymbolicLink(Path.of(failed.file))) "A link that leads to no folder" else "File exists"
            else -> null
        }
        return listOfNotNull(failed.message, reason).joinToString(": ")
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

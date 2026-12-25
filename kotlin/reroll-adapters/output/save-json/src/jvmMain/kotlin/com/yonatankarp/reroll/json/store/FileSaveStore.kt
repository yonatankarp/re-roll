package com.yonatankarp.reroll.json.store

import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.Deleted
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.SaveStore
import com.yonatankarp.reroll.kernel.plugin.PluginId
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.charset.CharacterCodingException
import java.nio.file.AccessDeniedException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteIfExists
import kotlin.io.path.exists
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText

/**
 * Saves kept as files under [root]: a folder for each adventure, and in it a file for each save, named for the save's
 * name with every character but lower case letters, digits, `-` and `_` written as the `%xx` of its UTF-8 bytes, so no
 * two names share a file, even where file names are told apart neither by case nor by how an accent is written, and
 * none leads out of its folder; a name Windows keeps for a device (`con`, `nul`, `com1`) has its first letter so
 * written too, so it is kept in a file and never handed to the device. A name whose file name would pass what a file system holds is not kept. A save is
 * replaced whole or not at all: its text is written beside it and flushed to the disk first, then moved over it in
 * one step. A folder or a save that a link leads out of the root is neither written nor read, listed nor deleted.
 *
 * Each save's card is kept beside it in a file of the same name ending `.card`, replaced as the save is, once the
 * save has taken its place: a save that cannot be written leaves the save before it and its card as they were, and a
 * card that cannot be written once its save was is thrown away where it can be, so the save is listed with none
 * rather than by the card of the save it replaced (a crash between the two leaves the new save shown by the card of
 * the one before until it is saved again). A save is thrown away before its card, so one that cannot be is
 * kept with its card as it was; a card left behind by a save thrown away is never listed. A save whose card is
 * missing is listed with none, and one whose card cannot be read is listed as unreadable.
 */
class FileSaveStore(private val root: Path) : SaveStore {
    override fun write(name: SaveName, text: SavedText, card: SaveCard): Saved {
        val file = file(name)
        if (file.length > LONGEST) return Saved.NameTooLong
        return try {
            val folder = root.resolve(name.adventure.toString()).createDirectories()
            inside(folder)
            replace(folder.resolve(file), text.text)
            // The save is kept by now: a card that cannot be written leaves it listed with none, never unkept.
            try {
                replace(folder.resolve(cardOf(file)), SaveCards.write(card))
            } catch (cardless: IOException) {
                forget(folder.resolve(cardOf(file)))
            }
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

    // shortcut: a root that cannot be listed lists nothing, as SaveStore.list has no way to say why; give it one if a
    // player ever needs to be told.
    override fun list(): List<SaveStore.Listed> = try {
        if (!root.isDirectory()) emptyList() else root.listDirectoryEntries().sorted().flatMap(::listed)
    } catch (failed: IOException) {
        emptyList()
    }

    override fun delete(name: SaveName): Deleted {
        val file = file(name)
        if (file.length > LONGEST) return Deleted.Gone
        val folder = root.resolve(name.adventure.toString())
        return try {
            if (!folder.exists()) return Deleted.Gone
            inside(folder)
            folder.resolve(file).deleteIfExists()
            // The save is gone by now: a card left without it is never listed, and the next save under its name replaces it.
            forget(folder.resolve(cardOf(file)))
            Deleted.Gone
        } catch (failed: IOException) {
            Deleted.NotDeleted(said(failed))
        }
    }

    // Only what this store writes is listed: a folder named for an adventure, under the root, and in it a save's file
    // whose name is one this store would give the save it names, so a file half written or put there by hand is not.
    private fun listed(folder: Path): List<SaveStore.Listed> {
        val adventure = PluginId.parse(folder.name) ?: return emptyList()
        if (!folder.isDirectory()) return emptyList()
        try {
            inside(folder)
        } catch (outside: IOException) {
            return emptyList()
        }
        return folder.listDirectoryEntries("*$SAVE").sorted().mapNotNull { save ->
            val name = nameOf(save.name)?.let { SaveName(adventure, it) } ?: return@mapNotNull null
            if (file(name) != save.name || !save.isRegularFile()) return@mapNotNull null
            cardIn(name, folder.resolve(cardOf(save.name)))
        }
    }

    private fun cardIn(name: SaveName, file: Path): SaveStore.Listed = try {
        inside(file)
        SaveCards.read(file.readText())?.let { SaveStore.Listed.Carded(name, it) }
            ?: SaveStore.Listed.Unreadable(name, "${file.name} is not a save's card")
    } catch (missing: NoSuchFileException) {
        SaveStore.Listed.Bare(name)
    } catch (failed: IOException) {
        SaveStore.Listed.Unreadable(name, said(failed))
    }

    private fun replace(file: Path, text: String) {
        val written = Files.createTempFile(file.parent, ".", ".tmp")
        try {
            FileChannel.open(written, StandardOpenOption.WRITE).use { channel ->
                channel.write(ByteBuffer.wrap(text.toByteArray(Charsets.UTF_8)))
                channel.force(true)
            }
            Files.move(written, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            written.deleteIfExists()
        }
    }

    // A card thrown away where it can be: one that cannot be is left, since its save is what counts.
    private fun forget(card: Path): Boolean = try {
        card.deleteIfExists()
    } catch (stuck: IOException) {
        false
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

    // Every character of it is one byte, so its length is the bytes a file system counts. A dot is always written as
    // its %xx, so only a whole name can be one Windows keeps for a device, which then has its first letter so written.
    private fun file(name: SaveName): String {
        val written = name.name.toByteArray(Charsets.UTF_8).joinToString("") { byte ->
            val char = byte.toInt().toChar()
            if (char in 'a'..'z' || char in '0'..'9' || char == '-' || char == '_') "$char" else "%%%02x".format(byte)
        }
        val unlikeADevice = if (DEVICE.matches(written)) "%%%02x".format(written[0].code) + written.drop(1) else written
        return unlikeADevice + SAVE
    }

    // The name a save's file was given, its `%xx` read back as bytes, or none when they are not UTF-8 or the file
    // name holds a `%` not followed by two hex digits.
    private fun nameOf(file: String): String? {
        val written = file.removeSuffix(SAVE)
        val bytes = ByteArrayOutputStream()
        var at = 0
        while (at < written.length) {
            if (written[at] == '%') {
                bytes.write(written.substring(at + 1, minOf(at + 3, written.length)).takeIf { it.length == 2 }?.toIntOrNull(16) ?: return null)
                at += 3
            } else {
                bytes.write(written[at].code)
                at++
            }
        }
        return try {
            Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes.toByteArray())).toString()
        } catch (malformed: CharacterCodingException) {
            null
        }
    }

    private fun cardOf(save: String): String = save.removeSuffix(SAVE) + CARD

    private companion object {
        const val SAVE = ".json"
        const val CARD = ".card"

        /** The longest file name the common file systems hold, in bytes. */
        const val LONGEST = 255

        /** The names Windows keeps for its devices, with an extension or without. */
        val DEVICE = Regex("con|prn|aux|nul|com[0-9]|lpt[0-9]")
    }
}

package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.ui.preferences.Preferences
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import kotlin.io.path.createDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText

/**
 * The player's preferences, kept in the file at [path]. One that is not there, or cannot be read, holds the game's
 * own. A change is written to a file beside it first and then moved into its place, so a game stopped halfway through
 * writing leaves the old preferences whole; one that cannot be written is not remembered, leaves nothing beside it,
 * and applies for now all the same.
 */
class PreferencesFile(private val path: Path) {
    /** The preferences kept, or the game's own. */
    fun read(): Preferences = try {
        Preferences.read(text())
    } catch (_: IOException) {
        Preferences()
    }

    /**
     * The file's text, tried again a few times a moment apart: Windows refuses to open a file for the instant another
     * is being moved into its place. A file that is not there is not waited for, so the first start reads at once.
     */
    private fun text(): String {
        repeat(READ_TRIES - 1) {
            try {
                return path.readText()
            } catch (missing: NoSuchFileException) {
                throw missing
            } catch (_: IOException) {
                Thread.sleep(1)
            }
        }
        return path.readText()
    }

    /** Keeps [preferences] in place of those kept. */
    // One write at a time, so the one made as the game quits waits for one under way and lands last.
    @Synchronized
    fun write(preferences: Preferences) {
        try {
            val folder = path.toAbsolutePath().parent.createDirectories()
            val written = Files.createTempFile(folder, path.fileName.toString(), ".new")
            // Once moved, the file beside it is gone; one left by a write that failed is taken away.
            try {
                written.writeText(preferences.written())
                try {
                    Files.move(written, path, ATOMIC_MOVE, REPLACE_EXISTING)
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(written, path, REPLACE_EXISTING)
                }
            } finally {
                Files.deleteIfExists(written)
            }
        } catch (_: IOException) {
            Unit
        }
    }
}

private const val READ_TRIES = 5

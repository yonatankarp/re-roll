package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.output.ContentFolder
import java.awt.EventQueue
import java.awt.FileDialog
import java.awt.Frame
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

/**
 * The application's [ContentFolder] on a desktop: [folder] opened in the system's file manager, and a zip picked with
 * its file dialog.
 */
class DesktopFolder(private val folder: Path, private val system: String = System.getProperty("os.name")) : ContentFolder {
    /** Opens the folder with the system's own opener, not waited on, since Windows' explorer ends with 1 even when it opens it. */
    override fun open() {
        ProcessBuilder(openerOf(system), folder.toString()).start()
    }

    /**
     * The zip picked in the system's file dialog, shown on the thread that draws while the asker waits, or there and
     * then when the asker is that thread, which may not wait on itself.
     */
    override fun pickZip(): ByteArray? {
        var picked: Path? = null
        val pick = { picked = pickedInTheDialog() }
        if (EventQueue.isDispatchThread()) pick() else EventQueue.invokeAndWait(pick)
        return picked?.let(::bytesOf)
    }
}

// The zip's bytes, one too big to hold refused as a failure to read it rather than running out of memory.
private fun bytesOf(zip: Path): ByteArray {
    if (Files.size(zip) > MOST_HELD) throw IOException("The zip is more than 2 GB, which is too big.")
    return Files.readAllBytes(zip)
}

// The most bytes an array holds.
private const val MOST_HELD = Int.MAX_VALUE - 8L

// The file picked in a modal dialog showing zips, none when it is cancelled.
private fun pickedInTheDialog(): Path? {
    val owner: Frame? = null
    val dialog = FileDialog(owner, PICK_A_ZIP, FileDialog.LOAD)
    dialog.setFilenameFilter { _, name -> name.endsWith(".zip", ignoreCase = true) }
    // Windows' dialog ignores the filter and takes a pattern instead.
    dialog.file = "*.zip"
    dialog.isVisible = true
    return dialog.files.firstOrNull()?.toPath()
}

/** The program each system opens a folder in its file manager with. */
internal fun openerOf(system: String): String = when {
    system.startsWith("Mac") -> "open"
    system.startsWith("Windows") -> "explorer"
    else -> "xdg-open"
}

private const val PICK_A_ZIP = "Install from a zip"

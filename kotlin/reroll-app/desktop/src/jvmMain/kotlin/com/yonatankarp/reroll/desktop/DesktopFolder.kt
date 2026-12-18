package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.output.ContentFolder
import java.awt.EventQueue
import java.awt.FileDialog
import java.awt.Frame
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

    /** The zip picked in the system's file dialog, shown on the thread that draws while the asker waits. */
    override fun pickZip(): ByteArray? {
        var picked: Path? = null
        EventQueue.invokeAndWait {
            val owner: Frame? = null
            val dialog = FileDialog(owner, PICK_A_ZIP, FileDialog.LOAD)
            dialog.setFilenameFilter { _, name -> name.endsWith(".zip", ignoreCase = true) }
            // Windows' dialog ignores the filter and takes a pattern instead.
            dialog.file = "*.zip"
            dialog.isVisible = true
            picked = dialog.files.firstOrNull()?.toPath()
        }
        return picked?.let(Files::readAllBytes)
    }
}

/** The program each system opens a folder in its file manager with. */
internal fun openerOf(system: String): String = when {
    system.startsWith("Mac") -> "open"
    system.startsWith("Windows") -> "explorer"
    else -> "xdg-open"
}

private const val PICK_A_ZIP = "Install from a zip"

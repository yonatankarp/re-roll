package com.yonatankarp.reroll.application.port.output

/**
 * The player's content folder as their system offers it: shown where they keep their files, and a zip they pick to
 * put in it. A desktop opens the folder in its file manager and picks with its file dialog; a phone, which has no
 * folder its player browses, answers with its own picker or share sheet.
 */
interface ContentFolder {
    /** Shows the folder. */
    fun open()

    /** The bytes of the zip the player picks, or null when they pick none. */
    fun pickZip(): ByteArray?
}

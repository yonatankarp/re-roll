package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.content.ZipInstalled

/** What unpacks a zip of content into the player's content folder, once it is checked. */
interface ContentInstaller {
    /** Installs [zip], or says why not; never [ZipInstalled.NonePicked]. */
    fun install(zip: ByteArray): ZipInstalled
}

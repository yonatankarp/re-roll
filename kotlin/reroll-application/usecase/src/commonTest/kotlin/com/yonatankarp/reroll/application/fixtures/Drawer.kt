package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.output.ContentFolder

/** A content folder whose player picks [picked], none when null, and which counts how often it is shown. */
internal class Drawer(private val picked: String? = null) : ContentFolder {
    var shown = 0
        private set

    override fun open() {
        shown++
    }

    override fun pickZip(): ByteArray? = picked?.encodeToByteArray()
}

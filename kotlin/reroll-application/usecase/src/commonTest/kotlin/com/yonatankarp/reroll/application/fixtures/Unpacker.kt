package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.content.ZipInstalled
import com.yonatankarp.reroll.application.port.output.ContentInstaller

/** An installer that answers every zip with [answer], and keeps each zip it is handed, as text. */
internal class Unpacker(private val answer: ZipInstalled = ZipInstalled.Installed(listOf("tale"))) : ContentInstaller {
    val handed = mutableListOf<String>()

    override fun install(zip: ByteArray): ZipInstalled {
        handed += zip.decodeToString()
        return answer
    }
}

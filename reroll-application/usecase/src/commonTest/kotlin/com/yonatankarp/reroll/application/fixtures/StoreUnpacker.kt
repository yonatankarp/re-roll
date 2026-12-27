package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.content.ZipInstalled
import com.yonatankarp.reroll.application.port.output.ContentInstaller

/**
 * Installs each zip it is handed, a zip being the id of the package it holds written out, and keeps those it installed,
 * in order; a zip of a package [refused] is refused instead.
 */
internal class StoreUnpacker(private val refused: Set<String> = emptySet()) : ContentInstaller {
    val installed = mutableListOf<String>()

    override fun install(zip: ByteArray): ZipInstalled {
        val pkg = zip.decodeToString()
        if (pkg in refused) return ZipInstalled.Refused("$pkg's zip holds no plugin.")
        installed += pkg
        return ZipInstalled.Installed(listOf(pkg))
    }
}

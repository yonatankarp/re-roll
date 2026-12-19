package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.content.InstallZip
import com.yonatankarp.reroll.application.port.input.content.ZipInstalled
import com.yonatankarp.reroll.application.port.output.ContentFolder
import com.yonatankarp.reroll.application.port.output.ContentInstaller
import com.yonatankarp.reroll.application.port.output.ContentSource

/**
 * [InstallZip]: the zip the player picks from [folder], installed by [installer]; once it is, [content] lets go of
 * what it read, so the adventures it holds are read afresh, a copy it replaced among them.
 */
class InstallZipService(
    private val folder: ContentFolder,
    private val installer: ContentInstaller,
    private val content: ContentSource,
) : InstallZip {
    override operator fun invoke(): ZipInstalled {
        val zip = folder.pickZip() ?: return ZipInstalled.NonePicked
        return installer.install(zip).also { installed ->
            when (installed) {
                is ZipInstalled.Installed -> content.forget()
                ZipInstalled.NonePicked, is ZipInstalled.Refused -> Unit
            }
        }
    }
}

package com.yonatankarp.reroll.yaml.install

import com.yonatankarp.reroll.application.port.input.content.ZipInstalled
import com.yonatankarp.reroll.application.port.output.ContentInstaller
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.scanPlugins
import java.nio.file.Path

/**
 * The application's [ContentInstaller] into the content [folder]: a zip is checked against the plugins under the
 * [roots] of [storage], so it neither replaces one the game ships nor takes one from another folder, then unpacked
 * there part by part (`adventures/<id>`, `rules/<id>`, `worlds/<id>`, `assets/<book>`, `library/<book>`). What was
 * installed is told by the plugins it held, or by its parts' names where it held none.
 */
class ZipInstaller(private val storage: Folders, private val roots: List<String>, private val folder: Path) : ContentInstaller {
    override fun install(zip: ByteArray): ZipInstalled {
        val listed = when (val listing = Listing.of(zip)) {
            Listing.NotAZip -> return ZipInstalled.Refused("That file isn't a zip the game can read.")
            Listing.TooBig -> return ZipInstalled.Refused("The zip unpacks to more than 4 GB, which is too big.")
            is Listing.Read -> listing
        }
        val known = scanPlugins(storage, roots).plugins.associate { it.manifest.id.value to it.root }
        val parts = when (val planned = planInstall(listed, known)) {
            is Planned.Refused -> return ZipInstalled.Refused(planned.said)
            is Planned.Ready -> planned.parts
        }
        return when (val unpacked = unpack(zip, parts, folder)) {
            Unpacked.Done -> ZipInstalled.Installed((parts.filter { it.folder.kind != null }.ifEmpty { parts }).map { it.name })
            is Unpacked.Refused -> ZipInstalled.Refused(unpacked.said)
        }
    }
}

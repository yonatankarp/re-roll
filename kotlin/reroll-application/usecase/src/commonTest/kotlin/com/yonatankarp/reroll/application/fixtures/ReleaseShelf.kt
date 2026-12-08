package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.output.Downloaded
import com.yonatankarp.reroll.application.port.output.Latest
import com.yonatankarp.reroll.application.port.output.ReleaseSource

/** Releases whose newest is [latest], each installer downloaded as [downloaded]; the installers asked for are kept. */
internal class ReleaseShelf(
    private val latest: Latest,
    private val downloaded: Downloaded = aSignedDownload(),
) : ReleaseSource {
    val downloads = mutableListOf<Installer>()

    override fun latest(): Latest = latest

    override fun download(installer: Installer): Downloaded {
        downloads += installer
        return downloaded
    }
}

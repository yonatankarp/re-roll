package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.installed.installed
import com.yonatankarp.reroll.yaml.plugin.Folders
import java.nio.file.Path

/** Where the d6 packs are, under the repository: their rules and their adventures. */
const val D6_PACKS = "kotlin/testing/d6"

/** The d6 adventures in the plugins under [roots] of [storage], each run played as [InstalledD6] binds it. */
fun d6Adventures(storage: Path, roots: List<String>): ContentSource = installed(Folders(storage), roots, InstalledD6)

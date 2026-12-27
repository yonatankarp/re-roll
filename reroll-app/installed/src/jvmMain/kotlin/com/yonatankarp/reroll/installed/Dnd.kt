package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.yaml.plugin.Folders
import java.nio.file.Path

/** Where the D&D adventures and the rules they play are, under the repository: the plugins the game ships. */
const val DND_PLUGINS = "plugins"

/**
 * The D&D adventures in the plugins under [roots] of [storage], but for the roots [placed] in a folder of their own
 * elsewhere, each run played as [InstalledDnd] binds it.
 */
fun dndAdventures(storage: Path, roots: List<String>, placed: Map<String, Path> = emptyMap()): ContentSource =
    installed(Folders(storage, placed), roots, InstalledDnd)

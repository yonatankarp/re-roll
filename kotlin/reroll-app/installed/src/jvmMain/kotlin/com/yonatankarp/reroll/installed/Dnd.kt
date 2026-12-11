package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.application.port.output.ContentSource
import java.nio.file.Path

/** Where the D&D adventures and the rules they play are, under the repository: the plugins the game ships. */
const val DND_PLUGINS = "plugins"

/** The D&D adventures in the plugins under [roots] of [storage], each run played as [InstalledDnd] binds it. */
fun dndAdventures(storage: Path, roots: List<String>): ContentSource = installed(storage, roots, InstalledDnd)

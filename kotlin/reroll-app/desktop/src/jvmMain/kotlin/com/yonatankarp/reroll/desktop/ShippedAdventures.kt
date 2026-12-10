package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.installed.DND_PLUGINS
import com.yonatankarp.reroll.installed.dndAdventures
import java.nio.file.Path

/**
 * The adventures the game ships with, in the plugins under [storage]: the D&D adventures and the rules they play,
 * each run played, saved and shown under D&D.
 */
fun shippedAdventures(storage: Path): ContentSource = dndAdventures(storage, listOf(DND_PLUGINS))

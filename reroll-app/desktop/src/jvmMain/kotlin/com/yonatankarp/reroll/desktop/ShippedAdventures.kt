package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.installed.CONTENT_ROOTS
import com.yonatankarp.reroll.installed.dndAdventures
import java.nio.file.Path

/**
 * The adventures under [storage]: the D&D adventures the game ships and the rules they play, then those of the player's
 * books, beside them or in a folder of their own elsewhere ([placed]), each run played, saved and shown under D&D.
 */
fun shippedAdventures(storage: Path, placed: Map<String, Path> = emptyMap()): ContentSource =
    dndAdventures(storage, CONTENT_ROOTS, placed)

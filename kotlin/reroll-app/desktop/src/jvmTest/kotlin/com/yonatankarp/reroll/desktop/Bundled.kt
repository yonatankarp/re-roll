package com.yonatankarp.reroll.desktop

import java.nio.file.Path

/** What the installers carry as the game's resources, the folder the installed game reads its content from. */
internal val bundled: Path = Path.of(requireNotNull(System.getProperty("reroll.bundled")) { "No bundled resources" }).resolve("common")

/** The repository the game is built from, whose plugins hold the content it ships. */
internal val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

package com.yonatankarp.reroll.desktop

import java.nio.file.Path
import kotlin.io.path.createDirectories

/**
 * The player's content folder, where their own adventures and rules go, and the books they install: the `plugins`
 * folder of the game's own folder, named by its bundle id, in the system's place for an application's data
 * ([appData]), where an earlier version of the game kept it too.
 */
fun playersFolder(
    home: Path = Path.of(System.getProperty("user.home")),
    system: String = System.getProperty("os.name"),
    environment: (String) -> String? = System::getenv,
): Path = appData(home, system, environment).resolve(BUNDLE_ID).resolve("plugins")

/** [folder] with a folder for each kind of content made in it if missing, so a player who opens it sees where each goes. */
fun madeWithItsFolders(folder: Path): Path = folder.also { made ->
    listOf("adventures", "rules", "worlds", "assets", "library").forEach { made.resolve(it).createDirectories() }
}

private const val BUNDLE_ID = "app.re-roll.desktop"

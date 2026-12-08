package com.yonatankarp.reroll.desktop

import java.nio.file.Path

/**
 * The folder the player's saves are kept in, under the place each system keeps an application's data for its user:
 * Application Support on a Mac, the roaming AppData on Windows, and the XDG data folder elsewhere, each found from
 * [home], the [system]'s name and its [environment].
 */
fun savesFolder(
    home: Path = Path.of(System.getProperty("user.home")),
    system: String = System.getProperty("os.name"),
    environment: (String) -> String? = System::getenv,
): Path {
    val data = when {
        system.startsWith("Mac") -> home.resolve("Library/Application Support")
        system.startsWith("Windows") -> environment("APPDATA")?.let(Path::of) ?: home.resolve("AppData/Roaming")
        else -> environment("XDG_DATA_HOME")?.takeIf { it.isNotEmpty() }?.let(Path::of) ?: home.resolve(".local/share")
    }
    return data.resolve(GAME_FOLDER).resolve("saves")
}

private const val GAME_FOLDER = "Re-roll"

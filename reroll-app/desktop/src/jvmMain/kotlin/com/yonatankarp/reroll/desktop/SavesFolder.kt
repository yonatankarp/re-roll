package com.yonatankarp.reroll.desktop

import java.nio.file.Path

/** The folder the player's saves are kept in, in the system's place for an application's data ([appData]). */
fun savesFolder(
    home: Path = Path.of(System.getProperty("user.home")),
    system: String = System.getProperty("os.name"),
    environment: (String) -> String? = System::getenv,
): Path = appData(home, system, environment).resolve(GAME_FOLDER).resolve("saves")

private const val GAME_FOLDER = "Re-roll"

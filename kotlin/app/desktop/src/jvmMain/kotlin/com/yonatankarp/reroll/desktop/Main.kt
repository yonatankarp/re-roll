package com.yonatankarp.reroll.desktop

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.Dimension
import java.nio.file.Path

/**
 * The desktop game, in a window of 1280 by 800 that may be made as narrow as a phone, over the storage the first
 * argument names, or the folder it runs in, its saves kept where the system keeps the player's own data. The window
 * is titled by the adventure and its scene during a run, and by the game's name elsewhere.
 */
fun main(args: Array<String>) {
    val storage = Path.of(args.firstOrNull() ?: "").toAbsolutePath()
    application {
        var playing by remember { mutableStateOf<String?>(null) }
        Window(::exitApplication, rememberWindowState(width = 1280.dp, height = 800.dp), title = playing ?: GAME) {
            LaunchedEffect(Unit) { window.minimumSize = Dimension(NARROWEST, SHORTEST) }
            Desktop(storage, RandomSeeds, savesFolder()) { playing = it }
        }
    }
}

private const val GAME = "Re-roll"

/** As narrow as a phone held upright, as the game's phone layout is drawn for. */
private const val NARROWEST = 360

/** Room for the bar, three lines of a scene and its first choice, the painting's band giving way to them at this height. */
private const val SHORTEST = 480

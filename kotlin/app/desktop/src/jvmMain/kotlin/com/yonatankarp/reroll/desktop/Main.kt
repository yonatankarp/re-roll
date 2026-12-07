package com.yonatankarp.reroll.desktop

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.nio.file.Path

/** The desktop game, in a window of 1280 by 800, over the storage the first argument names, or the folder it runs in. */
fun main(args: Array<String>) {
    val storage = Path.of(args.firstOrNull() ?: "").toAbsolutePath()
    application {
        Window(::exitApplication, rememberWindowState(width = 1280.dp, height = 800.dp), title = "Re-roll") {
            Desktop(storage, RandomSeeds)
        }
    }
}

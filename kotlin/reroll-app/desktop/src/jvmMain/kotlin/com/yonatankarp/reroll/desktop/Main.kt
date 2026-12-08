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
import com.yonatankarp.reroll.ui.frame.Confirmation
import com.yonatankarp.reroll.ui.look.BookTheme
import java.awt.Dimension
import java.nio.file.Path
import java.awt.Desktop as Platform

/**
 * The desktop game, in a window of 1280 by 800 that may be made as narrow as a phone, over the packs it was installed
 * with (Compose's resources folder, which ./gradlew :reroll-app:desktop:run fills too), its saves kept where the system keeps the player's own data. The window
 * is titled by the adventure and its scene during a run, and by the game's name elsewhere. Closing the window, or
 * quitting the game where the system has a way to (⌘Q on a Mac), asks first while a run goes on that is not kept. An
 * installed game (one whose launcher tells its version) looks for a newer release once, and closes once the player
 * has chosen to install it and its installer runs.
 */
fun main() {
    val storage = Path.of(System.getProperty("compose.application.resources.dir") ?: "").toAbsolutePath()
    val updates = updatesOf(System.getProperty("jpackage.app-version"))
    application {
        var playing by remember { mutableStateOf<String?>(null) }
        var unkept by remember { mutableStateOf(false) }
        var asking by remember { mutableStateOf(false) }
        Window({ if (unkept) asking = true else exitApplication() }, rememberWindowState(width = 1280.dp, height = 800.dp), title = playing ?: GAME) {
            LaunchedEffect(Unit) {
                window.minimumSize = Dimension(NARROWEST, SHORTEST)
                if (Platform.isDesktopSupported() && Platform.getDesktop().isSupported(Platform.Action.APP_QUIT_HANDLER)) {
                    Platform.getDesktop().setQuitHandler { _, quitting ->
                        if (unkept) {
                            quitting.cancelQuit()
                            asking = true
                        } else {
                            quitting.performQuit()
                        }
                    }
                }
            }
            Desktop(
                storage, RandomSeeds, savesFolder(), onTitle = { playing = it }, onUnkept = { unkept = it },
                updates = updates, onHandedOver = ::exitApplication,
            )
            if (asking) {
                BookTheme {
                    Confirmation(
                        "Quit the game? Where this run stands isn't saved, so it can't be taken up again from here.",
                        keep = "Keep playing", leave = "Quit", onKeep = { asking = false }, onLeave = ::exitApplication,
                    )
                }
            }
        }
    }
}

private const val GAME = "Re-roll"

/** As narrow as a phone held upright, as the game's phone layout is drawn for. */
private const val NARROWEST = 360

/** Room for the bar, three lines of a scene and its first choice, the painting's band giving way to them at this height. */
private const val SHORTEST = 480

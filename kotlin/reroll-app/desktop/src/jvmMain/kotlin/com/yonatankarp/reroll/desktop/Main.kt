package com.yonatankarp.reroll.desktop

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.yonatankarp.reroll.ui.frame.Confirmation
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.preferences.Preferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.nio.file.Path
import kotlin.math.roundToInt
import java.awt.Desktop as Platform

/**
 * The desktop game, in a window of 1280 by 800 that may be made as narrow as a phone, over the packs it was installed
 * with (Compose's resources folder, which ./gradlew :reroll-app:desktop:run fills too), its saves kept where the
 * system keeps the player's own data. The window is titled by the adventure and its scene during a run, and by the
 * game's name elsewhere. Closing the window, or quitting the game where the system has a way to (⌘Q on a Mac), asks
 * first while a run goes on that is not kept.
 * The player's preferences, the window's size among them, are kept beside the saves from one time to the next. An
 * installed game (one whose launcher tells its version) looks for a newer release once, and closes once the player
 * has chosen to install it and its installer runs.
 */
fun main() {
    val storage = Path.of(System.getProperty("compose.application.resources.dir") ?: "").toAbsolutePath()
    val updates = updatesOf(System.getProperty("jpackage.app-version"))
    val file = PreferencesFile(savesFolder().resolveSibling(PREFERENCES))
    var kept by mutableStateOf(file.read())
    application {
        var playing by remember { mutableStateOf<String?>(null) }
        var unkept by remember { mutableStateOf(false) }
        var asking by remember { mutableStateOf(false) }
        // What is kept last is written as the game is left, though the moment to keep it has not come yet.
        val quit = {
            file.write(kept)
            exitApplication()
        }
        // The game starts from the preferences kept; what changes after is the game's to hold and send up.
        val starting = remember { kept }
        val opening = onScreen(kept.window)
        val size = rememberWindowState(width = opening.width.dp, height = opening.height.dp)
        Window({ if (unkept) asking = true else quit() }, size, title = playing ?: GAME) {
            LaunchedEffect(size) {
                snapshotFlow { size.size }.drop(1).collect {
                    kept = kept.copy(window = Preferences.Window.within(it.width.value.roundToInt(), it.height.value.roundToInt()))
                }
            }
            // Kept off the thread that draws once the preferences have stayed the same for a moment, not at every step
            // of a slider or a drag.
            LaunchedEffect(Unit) {
                snapshotFlow { kept }.drop(1).collectLatest {
                    delay(SETTLED)
                    withContext(Dispatchers.IO) { file.write(it) }
                }
            }
            LaunchedEffect(Unit) {
                window.minimumSize = Dimension(Preferences.Window.NARROWEST, Preferences.Window.SHORTEST)
                if (Platform.isDesktopSupported() && Platform.getDesktop().isSupported(Platform.Action.APP_QUIT_HANDLER)) {
                    Platform.getDesktop().setQuitHandler { _, quitting ->
                        if (unkept) {
                            quitting.cancelQuit()
                            asking = true
                        } else {
                            file.write(kept)
                            quitting.performQuit()
                        }
                    }
                }
            }
            Desktop(
                storage, RandomSeeds, savesFolder(), onTitle = { playing = it }, onUnkept = { unkept = it },
                preferences = starting, onPreferences = { kept = it.copy(window = kept.window) },
                updates = updates, onHandedOver = quit,
            )
            if (asking) {
                BookTheme(isSystemInDarkTheme()) {
                    Confirmation(
                        "Quit the game? Where this run stands isn't saved, so it can't be taken up again from here.",
                        keep = "Keep playing", leave = "Quit", onKeep = { asking = false }, onLeave = quit,
                    )
                }
            }
        }
    }
}

private const val GAME = "Re-roll"

private const val PREFERENCES = "preferences.txt"

/** The window's size the first time the game is played. */
private const val WIDTH = 1280
private const val HEIGHT = 800

/** How long, in milliseconds, the preferences stay the same before they are kept. */
private const val SETTLED = 500L

/**
 * The window's size to open at: the one [kept], else the first time's, no larger than the screen it opens on leaves
 * room for, so a size kept on a larger screen still opens whole.
 */
private fun onScreen(kept: Preferences.Window?): Preferences.Window {
    val room = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
    return Preferences.Window.within(
        minOf(kept?.width ?: WIDTH, room.width),
        minOf(kept?.height ?: HEIGHT, room.height),
    )
}

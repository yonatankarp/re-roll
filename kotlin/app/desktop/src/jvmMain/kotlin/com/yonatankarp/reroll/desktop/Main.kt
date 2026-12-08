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
import java.awt.Dimension
import java.nio.file.Path
import kotlin.math.roundToInt
import java.awt.Desktop as Platform

/**
 * The desktop game, in a window of 1280 by 800 that may be made as narrow as a phone, over the storage the first
 * argument names, or the folder it runs in, its saves kept where the system keeps the player's own data. The window
 * is titled by the adventure and its scene during a run, and by the game's name elsewhere. Closing the window, or
 * quitting the game where the system has a way to (⌘Q on a Mac), asks first while a run goes on that is not kept.
 * The player's preferences, the window's size among them, are kept beside the saves from one time to the next.
 */
fun main(args: Array<String>) {
    val storage = Path.of(args.firstOrNull() ?: "").toAbsolutePath()
    val file = PreferencesFile(savesFolder().resolveSibling(PREFERENCES))
    var kept = file.read()
    application {
        var playing by remember { mutableStateOf<String?>(null) }
        var unkept by remember { mutableStateOf(false) }
        var asking by remember { mutableStateOf(false) }
        val size = rememberWindowState(width = (kept.window?.width ?: WIDTH).dp, height = (kept.window?.height ?: HEIGHT).dp)
        Window({ if (unkept) asking = true else exitApplication() }, size, title = playing ?: GAME) {
            // Kept once the window has stayed one size for a moment, not at every step of a drag.
            LaunchedEffect(size) {
                snapshotFlow { size.size }.drop(1).collectLatest {
                    delay(SETTLED)
                    kept = kept.copy(window = Preferences.Window(it.width.value.roundToInt(), it.height.value.roundToInt()))
                    file.write(kept)
                }
            }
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
                preferences = kept, onPreferences = { kept = it.copy(window = kept.window); file.write(kept) },
            )
            if (asking) {
                BookTheme(isSystemInDarkTheme()) {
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

private const val PREFERENCES = "preferences.txt"

/** The window's size the first time the game is played. */
private const val WIDTH = 1280
private const val HEIGHT = 800

/** How long, in milliseconds, the window keeps one size before that size is kept. */
private const val SETTLED = 500L

/** As narrow as a phone held upright, as the game's phone layout is drawn for. */
private const val NARROWEST = 360

/** Room for the bar, three lines of a scene and its first choice, the painting's band giving way to them at this height. */
private const val SHORTEST = 480

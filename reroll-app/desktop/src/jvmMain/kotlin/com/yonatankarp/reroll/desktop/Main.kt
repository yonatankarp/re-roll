package com.yonatankarp.reroll.desktop

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.yonatankarp.reroll.installed.BOOKS
import com.yonatankarp.reroll.ui.frame.Confirmation
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.withContext
import java.awt.GraphicsEnvironment
import java.nio.file.Path
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds
import java.awt.Desktop as Platform

/** Whether the release's smoke test started the game, which then quits once its window is up. */
internal val smoke: Boolean = System.getProperty("reroll.smoke") == "true"

/**
 * The desktop game, in a window of 1280 by 800 that may be made as narrow as a phone, over the adventures it was installed
 * with (Compose's resources folder), or those of the checkout ./gradlew :reroll-app:desktop:run names, its saves kept where the
 * system keeps the player's own data. The window is titled by the adventure and its scene during a run, and by the
 * game's name elsewhere. Closing the window, or quitting the game where the system has a way to (⌘Q on a Mac), asks
 * first while a run goes on that is not kept.
 * The player's preferences, the window's size among them, are kept beside the saves from one time to the next. An
 * installed game (one whose launcher tells its version) looks for a newer release once, and opens its download page in
 * the browser once the player has chosen to get it. Nothing moves where the system's own setting asks for less motion.
 * The player's own adventures are read from their content folder, made on the first start, or from a checkout's books.
 */
fun main() {
    // A checkout named by reroll.content is read in place of what was installed, its books beside its plugins.
    // shortcut: with neither property set (a jar run by hand) the working folder is read and the shelf comes up empty unsaid; tell it once the window has a notice for launch problems.
    val checkout = System.getProperty("reroll.content")
    val storage = Path.of(checkout ?: System.getProperty("compose.application.resources.dir") ?: "").toAbsolutePath()
    // A checkout's books are its own folder of them; an installed game's are the player's content folder, made if missing.
    // One that cannot be made holds nothing to list, and installing in it then says why it cannot be written.
    val books = if (checkout != null) storage.resolve(BOOKS) else playersFolder().let { runCatching { madeWithItsFolders(it) }.getOrDefault(it) }
    val updates = updatesOf(System.getProperty("jpackage.app-version"))
    val file = PreferencesFile(savesFolder().resolveSibling(PREFERENCES))
    val keeper = PreferencesKeeper(file.read(), file::write, CoroutineScope(SupervisorJob() + Dispatchers.IO))
    val room = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds.let { ScreenRoom(it.width, it.height) }
    // The game starts from the preferences kept; what changes after is the game's to hold and send up.
    val starting = keeper.kept
    application {
        var playing by remember { mutableStateOf<String?>(null) }
        var unkept by remember { mutableStateOf(false) }
        var asking by remember { mutableStateOf(false) }
        val quit = { keeper.quit { exitApplication() } }
        // Asked off the drawing thread, since Windows' answer takes a moment; until it comes, things move.
        var still by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { still = withContext(Dispatchers.IO) { stillAsked() } }
        val size = rememberWindowState(size = room.opening(starting.window))
        Window({ if (unkept) asking = true else quit() }, size, title = playing ?: GAME) {
            if (smoke) {
                LaunchedEffect(Unit) {
                    delay(5.seconds)
                    exitApplication()
                }
            }
            LaunchedEffect(size) {
                snapshotFlow { size.size }.drop(1).collect {
                    keeper.resized(it.width.value.roundToInt(), it.height.value.roundToInt())
                }
            }
            LaunchedEffect(Unit) {
                wearsTheIcon(window)
                window.minimumSize = room.least()
                if (Platform.isDesktopSupported() && Platform.getDesktop().isSupported(Platform.Action.APP_QUIT_HANDLER)) {
                    Platform.getDesktop().setQuitHandler { _, quitting ->
                        if (unkept) {
                            quitting.cancelQuit()
                            asking = true
                        } else {
                            keeper.quit(quitting::performQuit)
                        }
                    }
                }
            }
            Desktop(
                storage, RandomSeeds, savesFolder(), onTitle = { playing = it }, onUnkept = { unkept = it },
                preferences = starting, onPreferences = keeper::chosen, updates = updates, still = still,
                books = books, placed = checkout == null,
            )
            if (asking) {
                BookTheme(isSystemInDarkTheme(), still) {
                    Confirmation(
                        "Quit the game?",
                        "Where this run stands isn't saved, so it can't be taken up again from here.",
                        keep = "Keep playing", leave = "Quit", onKeep = { asking = false }, onLeave = quit,
                    )
                }
            }
        }
    }
}

private const val GAME = "Re-roll"

private const val PREFERENCES = "preferences.txt"

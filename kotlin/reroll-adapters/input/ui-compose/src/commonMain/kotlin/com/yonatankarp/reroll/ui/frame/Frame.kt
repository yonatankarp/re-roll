package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import com.yonatankarp.reroll.ui.look.paper

/**
 * The frame every screen is shown in: the leather bar, then the screen the navigation library has on top, starting at
 * [start], from the screens [screens] declares, each by its [Route], and during a [game] on a phone the bar at its
 * foot. The platform's back (a gesture, the Back button, Esc on desktop) goes back a screen. The frame reads the
 * window's [WidthClass] once and hands it to the screens ([LocalWidthClass]), naming no key on a phone's
 * ([LocalKeyNames]), and scales all text by the player's
 * [textSize]. The bar's Menu opens the game's other things: during a run, taking back the last choice, starting again
 * and leaving, and the saved games; then the text size a step down and up, what the player hears, [sound], and about the game. During a run
 * what is open over the page is the game screen's, so its drawers and the Menu are never open together; elsewhere the
 * Menu is the frame's own, put away as each screen is shown. The keys work from the moment a screen is shown, in its
 * drawers too: Ctrl or ⌘ with `=` or `+` raises the text size, with `-` lowers it and with `0` sets it back to the
 * book's own, and during a run the bar's own keys ([barKeys]). Each change of the text size or the sound is sent up
 * ([onTextSize], [onSound]).
 */
@Composable
fun Frame(
    start: Route,
    textSize: TextSize,
    onTextSize: (TextSize) -> Unit,
    sound: SoundSettings,
    onSound: (SoundSettings) -> Unit,
    game: GameBar? = null,
    screens: NavGraphBuilder.(NavController) -> Unit,
) {
    val width = WidthClass.current()
    val navigation = rememberNavController()
    val density = LocalDensity.current
    val scaled = Density(density.density, density.fontScale * textSize.percent / 100f)
    val showing by navigation.currentBackStackEntryAsState()
    var menuOpen by rememberSaveable(showing?.id) { mutableStateOf(false) }
    // A phone names no key: its keyboard is on screen, if anywhere, and a window that narrow is laid out as a phone.
    val keys = LocalKeyNames.current.takeUnless { width == WidthClass.Phone }
    CompositionLocalProvider(LocalWidthClass provides width, LocalDensity provides scaled, LocalKeyNames provides keys) {
        Bars(
            // The frame holds the keyboard whenever a screen comes and takes it for none of its own, so the keys work
            // on a screen just opened, before anything in it was clicked.
            Modifier.paper().holdsTheKeyboard(showing),
            width,
            game,
            menuOpen,
            onMenu = { menuOpen = it },
            keys = { event -> textSize.keyed(event)?.also(onTextSize) != null },
            menu = { MenuItems(game, textSize, onTextSize, sound, onSound) },
        ) { NavHost(navigation, start) { screens(navigation) } }
    }
}

/**
 * What the frame draws around a [screen]: the leather bar at [width], then the screen with the Menu's [menu] and, on a
 * phone, More over it, and during a [game] on a phone the bar at its foot. During a run the Menu is the [game]'s to
 * open and put away; elsewhere it is open while [menuOpen] is, and [onMenu] is told when it is pressed or put away.
 * The frame's [keys], then during a run the bar's ([barKeys]), are read wherever the keyboard is in it, its drawers
 * too, after whatever holds the keyboard has had them, so a text field keeps its own.
 */
@Composable
internal fun Bars(
    modifier: Modifier,
    width: WidthClass,
    game: GameBar?,
    menuOpen: Boolean,
    onMenu: (Boolean) -> Unit,
    keys: (KeyEvent) -> Boolean,
    menu: @Composable () -> Unit,
    screen: @Composable () -> Unit,
) {
    val menuShown = game?.open == GameBar.Opened.Menu || game == null && menuOpen
    val toggleMenu = { game?.intents?.toggleMenu() ?: onMenu(!menuOpen) }
    val close = { game?.intents?.close() ?: onMenu(false) }
    val shortcuts = { event: KeyEvent -> keys(event) || game?.let { barKeys(event, it) } == true }
    CompositionLocalProvider(LocalShortcuts provides shortcuts) {
        Column(modifier.onKeyEvent(shortcuts).fillMaxSize()) {
            TopBar(width, game, menuShown, toggleMenu)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                screen()
                if (menuShown) Drawer("Menu", width, onClose = close) { menu() }
                if (game?.open == GameBar.Opened.More) Drawer("More", width, onClose = close) { MoreItems(game) }
            }
            if (game != null && !game.making && width == WidthClass.Phone) BottomBar(game)
        }
    }
}

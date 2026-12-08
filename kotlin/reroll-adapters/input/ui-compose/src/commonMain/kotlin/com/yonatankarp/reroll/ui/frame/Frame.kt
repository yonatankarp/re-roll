package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.look.Subheading
import com.yonatankarp.reroll.ui.look.paper

/**
 * The frame every screen is shown in: the leather bar, then the screen the navigation library has on top, starting at
 * [start], from the screens [screens] declares, each by its [Route]. The platform's back (a gesture, the Back button,
 * Esc on desktop) goes back a screen. The frame reads the window's [WidthClass] once and hands it to the screens
 * ([LocalWidthClass]), and scales all text by the player's [textSize], which Ctrl or ⌘ with `=` or `+` raises, with
 * `-` lowers and with `0` sets back to the book's own, from the moment a screen is shown, each change sent up
 * ([onTextSize]). The bar's Sound opens the drawer of what the player hears, [sound], each change sent up ([onSound]).
 * On a phone the bar's one Settings button opens a single drawer with the sound at its top, ready to change at once,
 * and About below it, scrolled to. One drawer is open at a time, and none once the window is made a width whose bar
 * has other buttons. The bar shows the figures of [player]'s sheet while a run with a party is played.
 */
@Composable
fun Frame(
    start: Route,
    textSize: TextSize,
    onTextSize: (TextSize) -> Unit,
    sound: SoundSettings,
    onSound: (SoundSettings) -> Unit,
    player: Sheet? = null,
    screens: NavGraphBuilder.(NavController) -> Unit,
) {
    val width = WidthClass.current()
    // Kept while the bar keeps its buttons: a phone's bar has Settings in place of Sound and About.
    var open by rememberSaveable(width == WidthClass.Phone) { mutableStateOf<BarDrawer?>(null) }
    val navigation = rememberNavController()
    val density = LocalDensity.current
    val scaled = Density(density.density, density.fontScale * textSize.percent / 100f)
    // The frame holds the keyboard whenever a screen comes and takes it for none of its own, so the text size's keys
    // work on a screen just opened, before anything in it was clicked.
    val showing by navigation.currentBackStackEntryAsState()
    CompositionLocalProvider(LocalWidthClass provides width, LocalDensity provides scaled) {
        Column(
            Modifier.fillMaxSize().paper()
                .onPreviewKeyEvent { event -> textSize.keyed(event)?.also(onTextSize) != null }
                .holdsTheKeyboard(showing),
        ) {
            TopBar(
                textSize, onTextSize, width,
                onSound = { open = BarDrawer.Sound },
                onAbout = { open = BarDrawer.About },
                onSettings = { open = BarDrawer.Settings },
                player = player,
            )
            Box(Modifier.fillMaxSize()) {
                NavHost(navigation, start) { screens(navigation) }
                when (open) {
                    BarDrawer.About -> Drawer("About", width, onClose = { open = null }) { About() }
                    BarDrawer.Sound -> Drawer("Sound", width, onClose = { open = null }) { SoundPanel(sound, onSound) }
                    BarDrawer.Settings -> Drawer("Settings", width, onClose = { open = null }) {
                        SoundPanel(sound, onSound)
                        Subheading("About")
                        About()
                    }
                    null -> Unit
                }
            }
        }
    }
}

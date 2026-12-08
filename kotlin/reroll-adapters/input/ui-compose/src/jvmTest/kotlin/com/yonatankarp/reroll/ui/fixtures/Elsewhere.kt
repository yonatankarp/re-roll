package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavController
import androidx.navigation.compose.composable
import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.frame.Frame
import com.yonatankarp.reroll.ui.frame.Route
import com.yonatankarp.reroll.ui.frame.TextSize
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlinx.serialization.Serializable

/** A screen beyond the shelf, for going there and back. */
@Serializable
data object Elsewhere

const val ON_THE_SHELF = "On the shelf"
const val GO_ELSEWHERE = "Go elsewhere"
const val ELSEWHERE = "Somewhere else"

/** The frame with two screens: the shelf, with a way to go [Elsewhere], and that screen, its text size and sound kept here. */
@Composable
fun aFrameWithTwoScreens() {
    var textSize by remember { mutableStateOf(TextSize.Regular) }
    var sound by remember { mutableStateOf(SoundSettings()) }
    BookTheme {
        Frame(Route.Shelf, textSize, { textSize = it }, sound, { sound = it }) { navigation: NavController ->
            composable<Route.Shelf> {
                Text(ON_THE_SHELF)
                BookButton(GO_ELSEWHERE, { navigation.navigate(Elsewhere) })
            }
            composable<Elsewhere> { Text(ELSEWHERE) }
        }
    }
}

package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.fixtures.PressedOnTheBar
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.FrameShortcut
import com.yonatankarp.reroll.ui.table.bar
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ShortcutNamesTest {
    @Test
    fun `the keys named with a modifier are the keys the bar and the text size take`() = inADesktopWindow {
        val game = checkNotNull(theOldRoadAt("road").bar(PressedOnTheBar()) {})
        var taken = false
        setContent {
            Box(
                Modifier.size(10.dp).testTag("keys").onKeyEvent {
                    val took = barKeys(it, game) || TextSize.Large.keyed(it) != null
                    taken = taken || took
                    took
                }.focusable(),
            )
        }
        onNodeWithTag("keys").requestFocus()
        // Equals is Plus unshifted, and 0 puts the words back, which no control does of itself.
        val letters = ('A'..'Z').map { it.toString() }
        val keys = letters.zip(LETTERS) + listOf("+" to Key.Plus, "-" to Key.Minus)
        val handled = keys.filter { (_, key) ->
            taken = false
            onNodeWithTag("keys").performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(key) } }
            taken
        }.map { it.first }
        assertEquals(FrameShortcut.entries.map { it.letter }.toSet(), handled.toSet())
    }

    private companion object {
        val LETTERS = listOf(
            Key.A, Key.B, Key.C, Key.D, Key.E, Key.F, Key.G, Key.H, Key.I, Key.J, Key.K, Key.L, Key.M,
            Key.N, Key.O, Key.P, Key.Q, Key.R, Key.S, Key.T, Key.U, Key.V, Key.W, Key.X, Key.Y, Key.Z,
        )
    }
}

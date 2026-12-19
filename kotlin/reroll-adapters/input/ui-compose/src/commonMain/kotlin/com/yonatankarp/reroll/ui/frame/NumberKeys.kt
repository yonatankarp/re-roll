package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint

/**
 * The number keys that pick the first choice, tile or row to the twelfth: 1 to 9, then 0, − and = for the tenth to
 * the twelfth, as the seals show them. A key picks by the digit it types, which covers the number pad, or else by
 * being one of the number row's keys, so the row picks on a layout whose top row types other characters unshifted,
 * as AZERTY's does (its 6 types a hyphen, which picks the sixth). A key held down picks once: until it is let go, its repeats are taken for
 * it still being held, so holding a digit never runs on through the pages after. Nothing is picked with Alt, Ctrl,
 * ⌘ or Shift held, which belong to other shortcuts.
 */
class NumberKeys {
    private val held = mutableSetOf<Key>()

    /** The number from 1 to 12 that [event] picks, or none. */
    fun picked(event: KeyEvent): Int? {
        if (event.type == KeyEventType.KeyUp) held -= event.key
        if (event.type != KeyEventType.KeyDown || event.isAltPressed || event.isCtrlPressed || event.isMetaPressed || event.isShiftPressed) {
            return null
        }
        val number = (event.utf16CodePoint - '0'.code).takeIf { it in 0..9 }?.let { if (it == 0) TENTH else it }
            ?: (NUMBER_ROW.indexOf(event.key) + 1).takeIf { it > 0 }
        return number?.takeIf { held.add(event.key) }
    }
}

/** The number row's keys from 1 to 9, then 0, − and =. */
private val NUMBER_ROW = listOf(
    Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine, Key.Zero, Key.Minus, Key.Equals,
)

/** What 0 picks: it follows 9 on the number row. */
private const val TENTH = 10

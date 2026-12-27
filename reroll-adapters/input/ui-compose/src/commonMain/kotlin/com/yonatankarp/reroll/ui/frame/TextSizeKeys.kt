package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type

/**
 * The text size [event] asks for from this one: Ctrl, or ⌘ on a Mac, with `=` or `+` the step above, with `-` the step
 * below, with `0` the book's own; at an end, or for any other key, none.
 */
internal fun TextSize.keyed(event: KeyEvent): TextSize? {
    if (event.type != KeyEventType.KeyDown || !(event.isCtrlPressed || event.isMetaPressed)) return null
    return when (event.key) {
        Key.Equals, Key.Plus, Key.NumPadAdd -> larger
        Key.Minus, Key.NumPadSubtract -> smaller
        Key.Zero, Key.NumPad0 -> TextSize.Regular.takeIf { it != this }
        else -> null
    }
}

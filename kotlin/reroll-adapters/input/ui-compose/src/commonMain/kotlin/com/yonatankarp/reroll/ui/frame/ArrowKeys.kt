package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager

/**
 * The arrow keys moving the keyboard's focus from a tile or a row inside this to the nearest control the way the arrow
 * points, as a grid or a list is walked; Return then presses the one reached. Where nothing lies that way the key is
 * let go. A control inside that takes the arrows itself, such as a text field, keeps them.
 */
@Composable
fun Modifier.movedByArrows(): Modifier {
    val focus = LocalFocusManager.current
    return onKeyEvent { event -> event.arrow()?.let(focus::moveFocus) ?: false }
}

/** The way the arrow key [this] presses points, or none for any other key or its release. */
private fun KeyEvent.arrow(): FocusDirection? = when {
    type != KeyEventType.KeyDown -> null
    key == Key.DirectionLeft -> FocusDirection.Left
    key == Key.DirectionRight -> FocusDirection.Right
    key == Key.DirectionUp -> FocusDirection.Up
    key == Key.DirectionDown -> FocusDirection.Down
    else -> null
}

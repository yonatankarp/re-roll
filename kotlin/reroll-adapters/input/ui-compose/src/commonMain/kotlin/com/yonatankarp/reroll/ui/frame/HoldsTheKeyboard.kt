package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager

/**
 * Takes the keyboard each time [shown] changes, so the keys handled on what it is on work before anything in it was
 * clicked or stepped to. It is no stop of the keyboard's own: once the focus leaves it, for a control inside it or
 * anywhere else, it takes the focus again only when [shown] next changes, so Tab and Shift with Tab never land on it,
 * a place with no label and no ring. While it holds the keyboard, Tab steps to what it holds first; or [fromTheTop],
 * to the window's first control, and Shift with Tab to its last, as from nothing focused.
 */
@Composable
fun Modifier.holdsTheKeyboard(shown: Any?, fromTheTop: Boolean = false): Modifier {
    val keyboard = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    var holding by remember { mutableStateOf(false) }
    // Whether it has held the focus since it last asked: only the focus leaving it lets it go, never a stray word that
    // it is unfocused before its request is answered.
    val held = remember { booleanArrayOf(false) }
    LaunchedEffect(shown) {
        held[0] = false
        holding = true
        keyboard.requestFocus()
    }
    return focusProperties { canFocus = holding }
        .onFocusChanged {
            if (it.isFocused) {
                held[0] = true
            } else if (held[0]) {
                held[0] = false
                holding = false
            }
        }
        .onPreviewKeyEvent { event ->
            val stepped = fromTheTop && holding && event.type == KeyEventType.KeyDown && event.key == Key.Tab
            if (stepped) {
                focus.clearFocus()
                focus.moveFocus(if (event.isShiftPressed) FocusDirection.Previous else FocusDirection.Next)
            }
            stepped
        }
        .focusRequester(keyboard)
        .focusable()
}

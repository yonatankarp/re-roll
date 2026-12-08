package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged

/**
 * Takes the keyboard each time [shown] changes, so the keys handled on what it is on work before anything in it was
 * clicked or stepped to. It is no stop of the keyboard's own: once the focus leaves it, for a control inside it or
 * anywhere else, it takes the focus again only when [shown] next changes, so Tab and Shift with Tab never land on it,
 * a place with no label and no ring.
 */
@Composable
fun Modifier.holdsTheKeyboard(shown: Any?): Modifier {
    val keyboard = remember { FocusRequester() }
    var holding by remember { mutableStateOf(false) }
    LaunchedEffect(shown) {
        holding = true
        keyboard.requestFocus()
    }
    return focusProperties { canFocus = holding }
        .onFocusChanged { if (!it.isFocused) holding = false }
        .focusRequester(keyboard)
        .focusable()
}

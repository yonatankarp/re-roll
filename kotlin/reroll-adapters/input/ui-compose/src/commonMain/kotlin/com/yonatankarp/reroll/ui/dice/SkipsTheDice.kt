package com.yonatankarp.reroll.ui.dice

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput

/**
 * While dice are [rolling], any press or key within this puts them away ([onSkip]) and still does what it does: the
 * press or key is only watched, never taken.
 */
fun Modifier.skipsTheDice(rolling: Boolean, onSkip: () -> Unit): Modifier = this
    .pointerInput(rolling, onSkip) {
        if (!rolling) return@pointerInput
        awaitPointerEventScope {
            while (true) {
                if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) onSkip()
            }
        }
    }
    .onPreviewKeyEvent { event ->
        if (rolling && event.type == KeyEventType.KeyDown) onSkip()
        false
    }

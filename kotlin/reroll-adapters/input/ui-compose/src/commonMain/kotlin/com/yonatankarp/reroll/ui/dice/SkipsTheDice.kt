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
 * press or key is only watched, never taken. A press puts them away as it is let go, so what it pressed is still there to
 * take it even where putting them away changes the page, and only a press begun while they roll does.
 */
fun Modifier.skipsTheDice(rolling: Boolean, onSkip: () -> Unit): Modifier = this
    .pointerInput(rolling, onSkip) {
        if (!rolling) return@pointerInput
        awaitPointerEventScope {
            while (true) {
                if (awaitPointerEvent(PointerEventPass.Initial).type != PointerEventType.Press) continue
                while (awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed }) Unit
                onSkip()
            }
        }
    }
    .onPreviewKeyEvent { event ->
        if (rolling && event.type == KeyEventType.KeyDown) onSkip()
        false
    }

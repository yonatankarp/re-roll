package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * The board's zoom keys, read by the game screen wherever the keyboard is while a board is on it: `]` zooms in, `[`
 * zooms out and `F` fits the map. With Ctrl, ⌘ or Alt held they are not the board's, so the number keys and the text
 * size keep theirs.
 */
class ZoomKeys {
    private val pressed = MutableSharedFlow<Zoom>(extraBufferCapacity = 1)

    /** The zooms asked for by key, as each is pressed. */
    val asked: SharedFlow<Zoom> get() = pressed

    /** Whether [event] is one of the board's zoom keys, the zoom it asks for sent to the board if it is. */
    fun read(event: KeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown || event.isCtrlPressed || event.isMetaPressed || event.isAltPressed) return false
        // The character typed where the platform tells it, so another layout's brackets work; else the key by its place.
        val zoom = when (event.utf16CodePoint.toChar()) {
            ']' -> Zoom.In
            '[' -> Zoom.Out
            'f', 'F' -> Zoom.Fit
            else -> when (event.key) {
                Key.RightBracket -> Zoom.In
                Key.LeftBracket -> Zoom.Out
                Key.F -> Zoom.Fit
                else -> return false
            }
        }
        pressed.tryEmit(zoom)
        return true
    }

    /** A zoom the keys ask for. */
    enum class Zoom {
        /** One notch in. */
        In,

        /** One notch out. */
        Out,

        /** The whole map in view. */
        Fit,
    }
}

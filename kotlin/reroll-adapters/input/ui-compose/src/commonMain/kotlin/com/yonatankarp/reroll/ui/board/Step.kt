package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.input.key.Key

/** A step of the board's cursor, one square [across] and [down], as an arrow key moves it. */
internal enum class Step(val across: Int, val down: Int) {
    /** One square to the left. */
    Left(-1, 0),

    /** One square to the right. */
    Right(1, 0),

    /** One square up. */
    Up(0, -1),

    /** One square down. */
    Down(0, 1),
    ;

    companion object {
        /** The step [key] moves the cursor, none for a key that is not an arrow. */
        fun of(key: Key): Step? = when (key) {
            Key.DirectionLeft -> Left
            Key.DirectionRight -> Right
            Key.DirectionUp -> Up
            Key.DirectionDown -> Down
            else -> null
        }
    }
}

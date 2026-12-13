package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.shown.Combat

/** Fits the whole board in view, as a phone opens it zoomed in. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.fitted() {
    onNodeWithContentDescription(FIT).performClick()
    waitForIdle()
}

/** Where [square]'s middle is drawn on [board] fitted whole, or [zoomedIn] a notch, in the board's own pixels. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.middleOf(board: Combat.Board, square: Combat.Square, zoomedIn: Boolean = false): Offset {
    val size = onNodeWithTag(BOARD).fetchSemanticsNode().size
    val framing = Framing(Size(size.width.toFloat(), size.height.toFloat()), board.columns, board.rows, least = 0f)
    val view = if (zoomedIn) framing.zoomedIn(framing.fit()) else framing.fit()
    return view.offset + Offset((square.x + 0.5f) * view.side, (square.y + 0.5f) * view.side)
}

/** A point just inside [square]'s top left corner on [board] fitted whole, off the token standing there. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.cornerOf(board: Combat.Board, square: Combat.Square): Offset {
    val size = onNodeWithTag(BOARD).fetchSemanticsNode().size
    val view = Framing(Size(size.width.toFloat(), size.height.toFloat()), board.columns, board.rows, least = 0f).fit()
    return view.offset + Offset((square.x + 0.03f) * view.side, (square.y + 0.03f) * view.side)
}

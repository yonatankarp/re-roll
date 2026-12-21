package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.withKeyDown

/** Presses Tab once, the keyboard's step to the next control, in the window or the sheet or dialog over it. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.stepByKeyboard() {
    onAllNodes(isRoot()).onLast().performKeyInput { pressKey(Key.Tab) }
    waitForIdle()
}

/** Presses Shift with Tab once, the keyboard's step back to the control before, in the window. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.stepBackByKeyboard() {
    onAllNodes(isRoot()).onLast().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
    waitForIdle()
}

/**
 * Presses Enter on the control with the keyboard's focus, as a player pressing it by keyboard: in the sheet or dialog
 * over the window when one is open, whose focus is the one the keyboard reaches.
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.pressByKeyboard() {
    onAllNodes(isFocused()).onLast().performKeyInput { pressKey(Key.Enter) }
    waitForIdle()
}

/** What the control with the keyboard's focus says on it, or, for one drawn with a glyph alone, what it is read out as. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.focusedLabel(): List<String> {
    val said = onNode(isFocused()).fetchSemanticsNode().config
    return said.getOrNull(SemanticsProperties.Text)?.map { it.text } ?: said[SemanticsProperties.ContentDescription]
}

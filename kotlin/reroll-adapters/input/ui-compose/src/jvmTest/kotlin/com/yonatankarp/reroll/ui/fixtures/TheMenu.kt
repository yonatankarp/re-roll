package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick

/** Presses the bar's button, or a phone's bottom bar's place, named [name]. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.pressOnTheBar(name: String) {
    onNodeWithContentDescription(name).performClick()
    waitForIdle()
}

/** Opens the bar's Menu. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.openTheMenu() = pressOnTheBar(MENU)

/** Makes the text [steps] steps larger by the Menu's A+, then puts the Menu away. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.largerBy(steps: Int) {
    openTheMenu()
    repeat(steps) { onNodeWithText(LARGER).performClick() }
    onNodeWithContentDescription(CLOSE).performClick()
    waitForIdle()
}

/** Opens the bar's Menu during a run and presses its Back to the menu. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.leaveByTheMenu() {
    openTheMenu()
    onNode(hasText(BACK_TO_THE_MENU) and hasAnyAncestor(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, MENU))).performClick()
    waitForIdle()
}

/** Opens the bar's Menu during a run and presses its Restart. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.restartByTheMenu() {
    openTheMenu()
    onNodeWithText(RESTART).performClick()
    waitForIdle()
}

/** Opens the bar's Menu and turns to its About. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.openAbout() {
    openTheMenu()
    turnToAbout()
}

/** Turns the open Menu to its About ribbon. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.turnToAbout() {
    onNode(hasText(ABOUT) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).performClick()
    waitForIdle()
}

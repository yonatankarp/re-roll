package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner

/**
 * The platform's back, as Android's Back button, a phone's back gesture and Esc in a desktop window send it: one back,
 * completed, to the screen [watched] shows.
 */
class PlatformBack {
    private var dispatcher: NavigationEventDispatcher? = null

    /** [content], with this back reaching it. */
    @Composable
    fun watched(content: @Composable () -> Unit) {
        dispatcher = requireNotNull(LocalNavigationEventDispatcherOwner.current) { "The window sends no back" }.navigationEventDispatcher
        content()
    }

    /** Goes back once, then waits for the screen to settle. */
    @OptIn(ExperimentalTestApi::class)
    fun ComposeUiTest.pressBack() {
        runOnUiThread {
            val input = DirectNavigationEventInput()
            requireNotNull(dispatcher) { "Nothing is shown" }.addInput(input)
            input.backCompleted()
        }
        waitForIdle()
    }
}

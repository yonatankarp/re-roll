package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runDesktopComposeUiTest
import kotlinx.coroutines.runBlocking
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.awaitPendingResourceStateLoads

/** A desktop window the game starts in, 1280 by 800. */
// The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
@Suppress("DEPRECATION")
@OptIn(ExperimentalTestApi::class)
fun inADesktopWindow(test: DesktopComposeUiTest.() -> Unit) = runDesktopComposeUiTest(1280, 800) { test() }

/** A window as wide as a tablet held upright, 700 by 1000. */
// The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
@Suppress("DEPRECATION")
@OptIn(ExperimentalTestApi::class)
fun inATabletWindow(test: DesktopComposeUiTest.() -> Unit) = runDesktopComposeUiTest(700, 1000) { test() }

/** A window as wide as a phone held upright, 400 by 860, naming no key as a phone does ([OnAPhone]). */
// The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
@Suppress("DEPRECATION")
@OptIn(ExperimentalTestApi::class)
fun onAPhone(test: OnAPhone.() -> Unit) = runDesktopComposeUiTest(400, 860) { OnAPhone(this).test() }

/**
 * A test on a phone: everything it shows is shown without key names ([LocalKeyNames] null), as Android and iOS give,
 * though the test runs on the desktop, whose platform names its keys.
 */
@OptIn(ExperimentalTestApi::class)
class OnAPhone(val desktop: DesktopComposeUiTest) : ComposeUiTest by desktop {
    override fun setContent(composable: @Composable () -> Unit) =
        desktop.setContent { CompositionLocalProvider(LocalKeyNames provides null, content = composable) }
}

/** A desktop window as narrow as a phone, 400 by 860, laid out as a phone but naming its keys as the desktop does. */
// The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
@Suppress("DEPRECATION")
@OptIn(ExperimentalTestApi::class)
fun inANarrowDesktopWindow(test: DesktopComposeUiTest.() -> Unit) = runDesktopComposeUiTest(400, 860) { test() }

/** A window as tall as the colour and type sheet, 1280 by 1500. */
// The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
@Suppress("DEPRECATION")
@OptIn(ExperimentalTestApi::class)
fun inASheetWindow(test: DesktopComposeUiTest.() -> Unit) = runDesktopComposeUiTest(1280, 1500) { test() }

/** Waits until the fonts and every other resource being read have been read, and the screen has settled. */
@OptIn(ExperimentalTestApi::class, ExperimentalResourceApi::class)
fun ComposeUiTest.settled() {
    runBlocking { awaitPendingResourceStateLoads() }
    waitForIdle()
}

/** The desktop window a test runs in, on a phone too ([OnAPhone]). */
@OptIn(ExperimentalTestApi::class)
val ComposeUiTest.desktop: DesktopComposeUiTest get() = this as? DesktopComposeUiTest ?: (this as OnAPhone).desktop

package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.print.PrintedSheet

/** A window as big as an A4 page drawn two pixels to a point, 1190 by 1684. */
// The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
@Suppress("DEPRECATION")
@OptIn(ExperimentalTestApi::class)
fun onAPrintedPage(test: DesktopComposeUiTest.() -> Unit) = runDesktopComposeUiTest(PAGE_PIXELS_WIDE, PAGE_PIXELS_TALL) { test() }

/** The [page]th printed page of [sheet], from [adventure], two pixels to a point, its count of pages sent to [onPages]. */
@Composable
fun aPrintedPage(sheet: Sheet, page: Int = 0, adventure: String = THE_AMBUSH, onPages: (Int) -> Unit = {}) = BookTheme {
    CompositionLocalProvider(LocalDensity provides Density(PIXELS_A_POINT)) { PrintedSheet(sheet, adventure, page, onPages) }
}

/** The adventure a sheet is printed from. */
const val THE_AMBUSH = "Ambush on the Old Road"

private const val PIXELS_A_POINT = 2f
private const val PAGE_PIXELS_WIDE = 1190
private const val PAGE_PIXELS_TALL = 1684

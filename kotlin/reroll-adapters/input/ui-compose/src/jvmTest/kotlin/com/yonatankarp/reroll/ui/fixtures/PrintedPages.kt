package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.print.PrintedSheet
import com.yonatankarp.reroll.ui.print.Printout

/** A window as big as an A4 page drawn two pixels to a point, 1190 by 1684. */
// The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
@Suppress("DEPRECATION")
@OptIn(ExperimentalTestApi::class)
fun onAPrintedPage(test: DesktopComposeUiTest.() -> Unit) = runDesktopComposeUiTest(PAGE_PIXELS_WIDE, PAGE_PIXELS_TALL) { test() }

/** The [page]th printed page of [printout], from [place], two pixels to a point, its count of pages sent to [onPages]. */
@Composable
fun aPrintedPage(printout: Printout, page: Int = 0, place: String = THE_CAMP_ON_THE_ROAD, onPages: (Int) -> Unit = {}) = BookTheme {
    CompositionLocalProvider(LocalDensity provides Density(PIXELS_A_POINT)) { PrintedSheet(printout, place, page, onPages) }
}

/** The adventure a sheet is printed from. */
const val THE_AMBUSH = "Ambush on the Old Road"

/** Where in the adventure a sheet is printed from: its camp. */
const val THE_CAMP_ON_THE_ROAD = "$THE_AMBUSH · Camp in the Pines"

private const val PIXELS_A_POINT = 2f
private const val PAGE_PIXELS_WIDE = 1190
private const val PAGE_PIXELS_TALL = 1684

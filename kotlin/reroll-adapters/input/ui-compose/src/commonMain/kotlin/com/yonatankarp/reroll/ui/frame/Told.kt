package com.yonatankarp.reroll.ui.frame

import kotlinx.coroutines.CancellationException

/**
 * What [work] gives, or, where a use case it calls throws past what it tells, what was thrown told as [failed], so a
 * screen says so and never ends the game; a cancel still cancels.
 */
internal inline fun <T> told(failed: (String) -> T, work: () -> T): T = try {
    work()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (thrown: Exception) {
    failed(thrown.message ?: thrown.toString())
}

package com.yonatankarp.reroll.ui.fixtures

import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher

/**
 * A worker that holds the work it is given until it is let go ([letGo]), as a slow disk or a long reckoning does, and
 * from then on does what it is given at once; or, [free] from the first, until it is told to [hold].
 */
class HeldWorker(private var free: Boolean = false) : CoroutineDispatcher() {
    private val held = ArrayDeque<Runnable>()

    /** Holds the work given from now on, until it is let go. */
    fun hold() {
        free = false
    }

    override fun isDispatchNeeded(context: CoroutineContext): Boolean = !free

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        held += block
    }

    /** Does the work held, and any it gives on the way, and holds nothing from now on. */
    fun letGo() {
        free = true
        while (held.isNotEmpty()) held.removeFirst().run()
    }
}

package com.yonatankarp.reroll.ui.fixtures

import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher

/**
 * A worker that holds the work it is given until it is let go ([letGo]), as a slow disk or a long reckoning does, and
 * from then on does what it is given at once.
 */
class HeldWorker : CoroutineDispatcher() {
    private val held = ArrayDeque<Runnable>()
    private var free = false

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

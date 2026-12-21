package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.plugin.PluginId
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Sets out each adventure it is handed at a new table, numbered from 1 in the order they are handed, but first waits,
 * up to [patienceMillis], for a second adventure to be handed to it: two opens on two threads at once are then both
 * handed theirs before either is set out, unless one waits for the other to finish.
 */
internal class WaitingTables(private val patienceMillis: Long = 1000) : (PluginId, D6Adventure, D6Read) -> Opened {
    private val handed = AtomicInteger()
    private val arrivals = CountDownLatch(2)

    override fun invoke(id: PluginId, adventure: D6Adventure, content: D6Read): Opened {
        val laid = handed.incrementAndGet()
        arrivals.countDown()
        arrivals.await(patienceMillis, TimeUnit.MILLISECONDS)
        return Opened.Ready(LaidTable(id, laid))
    }
}

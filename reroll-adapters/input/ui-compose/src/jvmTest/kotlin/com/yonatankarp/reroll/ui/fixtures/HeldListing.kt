package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import java.util.concurrent.CountDownLatch

/** A listing that gives no adventures until it is closed, so the shelf is caught while it is still listing. */
class HeldListing : ListAdventures, AutoCloseable {
    private val held = CountDownLatch(1)

    override fun invoke(): List<AdventureCard> {
        held.await()
        return emptyList()
    }

    override fun rootsOutside(): List<String> = emptyList()

    override fun close() = held.countDown()
}

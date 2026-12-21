package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.Deleted
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.SaveStore
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Saves whose every write is held until [release]d, or ten seconds at most: each write begun is counted in [begun],
 * the first told by [first], before it waits. Nothing is kept, listed or deleted.
 */
internal class HeldChest : SaveStore {
    val begun = AtomicInteger()
    val first = CountDownLatch(1)
    private val held = CountDownLatch(1)

    fun release() = held.countDown()

    override fun write(name: SaveName, text: SavedText, card: SaveCard): Saved {
        begun.incrementAndGet()
        first.countDown()
        held.await(10, TimeUnit.SECONDS)
        return Saved.Kept
    }

    override fun read(name: SaveName): SaveStore.Read = SaveStore.Read.Missing

    override fun list(): List<SaveStore.Listed> = emptyList()

    override fun delete(name: SaveName): Deleted = Deleted.Gone
}

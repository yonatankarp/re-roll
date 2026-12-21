package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.ui.preferences.Preferences
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Where preferences are written: each write recorded once it is done. When [holdingTheFirst], the first write tells it
 * has begun and is held there until [letGo], as a slow disk would hold it.
 */
class WrittenPreferences(private val holdingTheFirst: Boolean = false) {
    val written: MutableList<Preferences> = Collections.synchronizedList(mutableListOf())
    val firstBegun = CountDownLatch(1)
    private val held = CountDownLatch(1)

    fun write(preferences: Preferences) {
        if (holdingTheFirst && firstBegun.count > 0) {
            firstBegun.countDown()
            held.await(HELD_AT_MOST, TimeUnit.SECONDS)
        }
        written += preferences
    }

    fun letGo() = held.countDown()
}

private const val HELD_AT_MOST = 5L

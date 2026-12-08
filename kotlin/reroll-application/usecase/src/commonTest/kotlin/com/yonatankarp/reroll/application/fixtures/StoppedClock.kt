package com.yonatankarp.reroll.application.fixtures

import kotlin.time.Clock
import kotlin.time.Instant

/** A clock that always says [now]. */
internal class StoppedClock(private val now: Instant = NOON) : Clock {
    override fun now(): Instant = now
}

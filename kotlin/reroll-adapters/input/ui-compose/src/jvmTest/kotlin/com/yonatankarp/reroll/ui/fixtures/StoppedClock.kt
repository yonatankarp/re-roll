package com.yonatankarp.reroll.ui.fixtures

import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** A clock that always says [now], an hour past noon unless given. */
class StoppedClock(private val now: Instant = NOON + 1.hours) : Clock {
    override fun now(): Instant = now
}

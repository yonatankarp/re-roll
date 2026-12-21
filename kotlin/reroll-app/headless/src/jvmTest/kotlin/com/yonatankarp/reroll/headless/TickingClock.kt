package com.yonatankarp.reroll.headless

import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** A clock that says noon on the eighth of December 2026 when first read, and a minute later each time after. */
internal class TickingClock : Clock {
    private var read = 0

    override fun now(): Instant = Instant.parse("2026-12-08T12:00:00Z") + (read++).minutes
}

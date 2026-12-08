package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.save.SaveCard
import kotlin.time.Instant

/** Noon on the eighth of December 2026, when the tests' saves are kept unless said. */
internal val NOON: Instant = Instant.parse("2026-12-08T12:00:00Z")

/** A card the player kept at [savedAt], noon unless said, of a story under way, showing nothing else. */
internal fun aPlayersCard(savedAt: Instant = NOON, kind: SaveCard.Kind = SaveCard.Kind.Manual) =
    SaveCard(kind, savedAt, null, null, null, false)

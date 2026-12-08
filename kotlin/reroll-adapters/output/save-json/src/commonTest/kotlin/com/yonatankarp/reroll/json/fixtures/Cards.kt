package com.yonatankarp.reroll.json.fixtures

import com.yonatankarp.reroll.application.port.input.save.SaveCard
import kotlin.time.Instant

/** Noon on the eighth of December 2026. */
internal val NOON: Instant = Instant.parse("2026-12-08T12:00:00Z")

/** The card of a save the player kept at noon, of a story under way that shows nothing else. */
internal val A_PLAYERS_CARD = SaveCard(SaveCard.Kind.Manual, NOON, null, null, null, false)

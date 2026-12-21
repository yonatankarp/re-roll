package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.bot.DefeatBand
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId

/**
 * The defeats the shipped D&D adventures may end in, played with D&D's tactics from seeds `bot-0` on: wide bands
 * around the rates measured, to catch a change that makes them harder or kills the party where it did not. The shipped
 * adventures are short and gentle, below the 15 to 45 percent the game aims for on Normal, so these bands do not hold
 * them to it. Book adventures stay out, since their ids do not belong in this repository.
 */
val DND_DEFEAT_BANDS: List<DefeatBand> = listOf(
    band("goblin-ambush", "story", 0, 10),
    band("goblin-ambush", "normal", 0, 15),
    band("goblin-ambush", "hard", 0, 25),
    band("haunted-house", "story", 0, 5),
    band("haunted-house", "normal", 0, 5),
    band("haunted-house", "hard", 0, 5),
)

private fun band(adventure: String, difficulty: String, low: Int, high: Int): DefeatBand =
    DefeatBand(PluginId.of(adventure), Option.Id(difficulty), low, high)

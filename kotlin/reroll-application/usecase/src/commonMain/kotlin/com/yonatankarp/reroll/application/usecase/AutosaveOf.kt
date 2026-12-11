package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.start.Seed

/** The end of every name the game keeps a run under itself, which no save the player names may have. */
internal const val AUTOSAVE = "-autosave"

/** The run of [adventure] from [seed]'s own autosave, its seed followed by [AUTOSAVE]. */
internal fun autosaveOf(adventure: PluginId, seed: Seed): SaveName = SaveName(adventure, "$seed$AUTOSAVE")

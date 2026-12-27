package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.start.Seed

/** The end of every name the game keeps a run under itself, which no save the player names may have. */
internal const val AUTOSAVE = "-autosave"

/** What comes between a run's seed and [AUTOSAVE] in the name of the run's earlier autosave. */
// shortcut: a seed ending in this shares its own autosave's name with the earlier autosave of the seed before it; pick
// an ending no seed may have if seeds the player types ever end so.
private const val EARLIER = "-earlier"

/** The run of [adventure] from [seed]'s own autosave, its seed followed by [AUTOSAVE]. */
internal fun autosaveOf(adventure: PluginId, seed: Seed): SaveName = SaveName(adventure, "$seed$AUTOSAVE")

/**
 * The run of [adventure] from [seed]'s earlier autosave: the one a save taken up would have written over, kept aside
 * when it stands further on than any kept there before.
 */
internal fun earlierAutosaveOf(adventure: PluginId, seed: Seed): SaveName = SaveName(adventure, "$seed$EARLIER$AUTOSAVE")

/** Whether [name] is a run's earlier autosave. */
internal fun isEarlierAutosave(name: SaveName): Boolean = name.name.endsWith("$EARLIER$AUTOSAVE")

/** The run an autosave kept under [name] is of, its own and its earlier one alike: the name without either ending. */
internal fun runOf(name: SaveName): SaveName = SaveName(name.adventure, name.name.removeSuffix(AUTOSAVE).removeSuffix(EARLIER))

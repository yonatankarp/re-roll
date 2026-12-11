package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId

/**
 * The defeats `--check` lets [adventure] end in, played with its tactics at [difficulty]: from [low] to [high] percent
 * of the runs, both included.
 */
data class DefeatBand(val adventure: PluginId, val difficulty: Option.Id, val low: Int, val high: Int) {
    init {
        require(low in 0..high && high <= 100) { "A defeat band runs from 0 to 100 percent, not $low to $high" }
    }

    /** Whether [defeats] of [runs] fall within the band, counted exactly, never rounded. */
    fun holds(defeats: Int, runs: Int): Boolean = 100L * defeats in low.toLong() * runs..high.toLong() * runs
}

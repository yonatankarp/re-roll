package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.application.port.input.play.Table
import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.adventure.Adventure

/**
 * Sets out each adventure it is handed at a new table, numbered from 1 in the order they are set out, as whoever
 * wires the content source does, and records each adventure it was handed, in turn.
 */
internal class Tables : (PluginId, Adventure<GainLuck, HasLuck, D6Check, D6Encounter>) -> Table {
    val handed = mutableListOf<Adventure<GainLuck, HasLuck, D6Check, D6Encounter>>()

    override fun invoke(id: PluginId, adventure: Adventure<GainLuck, HasLuck, D6Check, D6Encounter>): Table {
        handed += adventure
        return LaidTable(id, handed.size)
    }
}

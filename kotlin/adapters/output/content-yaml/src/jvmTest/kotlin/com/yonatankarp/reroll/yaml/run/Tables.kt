package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.yaml.adventure.D6Entry
import com.yonatankarp.reroll.yaml.content.Content

/** What a run of d6 adventures reads. */
internal typealias D6Read = Content.Read<D6Entry, GainLuck, HasLuck, D6Check, D6Encounter>

/**
 * Sets out each adventure it is handed at a new table, numbered from 1 in the order they are set out, as whoever
 * wires the content source does, and records each adventure it was handed, in turn, and the content of its run; or,
 * given [refusal], refuses every adventure with it, as a system does that finds the content of a run wrong.
 */
internal class Tables(private val refusal: Opened.Refused? = null) :
    (PluginId, Adventure<GainLuck, HasLuck, D6Check, D6Encounter>, D6Read) -> Opened {
    val handed = mutableListOf<Adventure<GainLuck, HasLuck, D6Check, D6Encounter>>()
    val contents = mutableListOf<D6Read>()

    override fun invoke(id: PluginId, adventure: Adventure<GainLuck, HasLuck, D6Check, D6Encounter>, content: D6Read): Opened {
        handed += adventure
        contents += content
        return refusal ?: Opened.Ready(LaidTable(id, handed.size))
    }
}

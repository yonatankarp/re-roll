package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.usecase.BoundTable
import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6Entry
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.fixtures.d6.save.D6Records
import com.yonatankarp.reroll.fixtures.d6.view.D6View
import com.yonatankarp.reroll.json.save.JsonSaveFormat
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.yaml.content.Content

/**
 * Sets each adventure it is handed out at a table of d6 whose runs are saved as JSON and shown as d6 shows them, as
 * whoever wires d6 does, and records it in [adventures] and the content of its run in [contents].
 */
internal class D6Tables {
    val adventures = mutableListOf<D6Adventure>()
    val contents = mutableListOf<Content.Read<D6Entry, GainLuck, HasLuck, D6Check, D6Encounter>>()

    fun table(
        id: PluginId,
        adventure: D6Adventure,
        content: Content.Read<D6Entry, GainLuck, HasLuck, D6Check, D6Encounter>,
    ): Opened {
        adventures += adventure
        contents += content
        return Opened.Ready(BoundTable(id, Game(D6System, adventure), JsonSaveFormat(D6Records), D6View, content.presentations.getValue(id)))
    }
}

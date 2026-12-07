package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.application.port.input.play.Table
import com.yonatankarp.reroll.application.usecase.BoundTable
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.save.D6Records
import com.yonatankarp.reroll.json.save.JsonSaveFormat
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.state.Game

/**
 * Sets each adventure it is handed out at a table of d6 whose runs are saved as JSON, as whoever wires d6 does, and
 * records it in [adventures].
 */
internal class D6Tables {
    val adventures = mutableListOf<D6Adventure>()

    fun table(id: PluginId, adventure: D6Adventure): Table =
        BoundTable(id, Game(D6System, adventure), JsonSaveFormat(D6Records)).also { adventures += adventure }
}

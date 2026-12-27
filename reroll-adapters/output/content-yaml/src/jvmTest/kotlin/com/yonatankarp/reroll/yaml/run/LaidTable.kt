package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.Table
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.start.Seed

/** The table of [adventure], the [laid]-th one set out. Nothing is played at it here. */
internal data class LaidTable(val adventure: PluginId, val laid: Int) : Table {
    override val settings: List<SystemSetting> = emptyList()

    override fun start(seed: Seed, settings: Map<SystemSetting.Id, Option.Id>): Session = error("Not played here")

    override fun load(text: SavedText): Loaded = error("Not played here")
}

package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.Table
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.start.Seed

/**
 * Content held in memory: the adventures [shelved], in the order they were put there, each opening at a table whose
 * rule system asks for [settings], but those [refused], which do not open; its roots [outside] are never read. Nothing
 * is played at a table. The plugins it holds are its adventures.
 */
class Bookcase(
    private val shelved: List<AdventureCard>,
    private val settings: List<SystemSetting> = emptyList(),
    private val refused: Set<PluginId> = emptySet(),
    private val outside: List<String> = emptyList(),
) : ContentSource {
    override fun adventures(): List<AdventureCard> = shelved

    override fun plugins(): Set<PluginId> = shelved.map { it.id }.toSet()

    override fun rootsOutside(): List<String> = outside

    override fun open(adventure: PluginId): Opened =
        if (adventure in refused) Opened.Refused(listOf(Issue(adventure.value, "scenes.yaml", "unknown scene \"attic\"")))
        else Opened.Ready(SetTable(settings))

    /** A table under a rule system that asks for [settings]. */
    private class SetTable(override val settings: List<SystemSetting>) : Table {
        override fun start(seed: Seed, settings: Map<SystemSetting.Id, Option.Id>): Session = error("Nothing is played here")

        override fun load(text: SavedText): Loaded = error("Nothing is played here")
    }
}

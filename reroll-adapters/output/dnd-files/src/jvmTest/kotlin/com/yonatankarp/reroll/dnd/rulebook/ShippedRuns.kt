package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.yaml.DndContent
import com.yonatankarp.reroll.dnd.yaml.content
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.content.Content
import java.nio.file.Path

/** The repository, whose `plugins` hold the shipped adventures and the SRD 5.2 as they ship. */
private val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

/** What D&D makes of a run of the shipped [adventure]. */
fun assembledShipped(adventure: String): Assembled = repository.content(adventure = adventure).assembled(adventure)

/** What D&D makes of this run's content, read for [adventure]. */
fun DndContent.assembled(adventure: String): Assembled = when (this) {
    is Content.Read -> assembled(entries, requireNotNull(adventures[PluginId.of(adventure)]) { "No adventure $adventure" }, derived, library::entry)
    is Content.Refused -> error("Refused: $issues")
}

/** The rulebook of a run of the shipped goblin-ambush, put together once. */
val goblinAmbushRulebook: Rulebook by lazy {
    when (val assembled = assembledShipped("goblin-ambush")) {
        is Assembled.Built -> assembled.rulebook
        is Assembled.Refused -> error("Refused: ${assembled.findings}")
    }
}

package com.yonatankarp.reroll.blackbox.fixtures

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.time.Instant

/** Noon on the tenth of December 2026, when every save listed here was kept. */
private val NOON = Instant.parse("2026-12-10T12:00:00Z")

/**
 * A save of [adventure] kept under [name] as the saves list it, kept by whoever [kind] names, after [steps] steps, of a
 * story that had [ended] or not.
 */
internal fun aKeptSave(
    name: String,
    kind: SaveCard.Kind = SaveCard.Kind.Manual,
    adventure: PluginId = LANDS,
    steps: Int? = 2,
    ended: Boolean = false,
): ListedSave = ListedSave.Kept(
    SaveName(adventure, name),
    AdventureCard(adventure, adventure.value, null, null, null),
    SaveCard(kind, NOON, null, null, null, ended, steps),
)

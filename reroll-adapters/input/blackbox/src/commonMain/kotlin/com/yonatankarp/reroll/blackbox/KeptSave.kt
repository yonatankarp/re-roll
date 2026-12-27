package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.kernel.plugin.PluginId

/**
 * A save as the list of saves shows it, with no time or place: who kept it ([kind]), the [name] the player gave it,
 * none for an autosave or a save of another adventure than the one played, the [adventure] it is of, the [steps]
 * played, its start and each answer, and whether its story had [ended].
 */
data class KeptSave(val kind: SaveCard.Kind, val name: String?, val adventure: PluginId, val steps: Int, val ended: Boolean)

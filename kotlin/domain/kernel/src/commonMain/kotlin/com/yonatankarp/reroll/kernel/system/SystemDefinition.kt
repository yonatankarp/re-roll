package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.content.ContentKind
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

/**
 * What a rule system is, apart from how it plays: its id, its version, which the plugins written for it ask for,
 * the SDK it was written for, and the names it adds.
 */
class SystemDefinition(
    val id: PluginId,
    val version: Version,
    sdk: CaretRange,
    val outcomes: Outcomes,
    contentKinds: Map<String, ContentKind>,
    settings: List<SystemSetting> = emptyList(),
) {
    /** What the player chooses as a game starts, in the order the system asks. */
    val settings: List<SystemSetting> = settings.toList()

    // shortcut: keyed by content folder, with "assets" reserved, moves out when the content adapter slice lands.
    val contentKinds: Map<String, ContentKind> = contentKinds.toMap()

    // A broken system is a programming error, so it fails at startup rather than reporting issues.
    init {
        require(id.value !in RESERVED_IDS) { "System $id: this id is reserved" }
        require(sdk.accepts(SDK_VERSION)) { "System $id: needs SDK $sdk, not $SDK_VERSION" }
        for (folder in this.contentKinds.keys) {
            require(folder != "assets") { "System $id: content folder \"$folder\" is reserved" }
        }
        for ((setting, sameId) in this.settings.groupBy { it.id }) {
            require(sameId.size == 1) { "System $id: two settings are called \"$setting\"" }
        }
    }

    private companion object {
        val RESERVED_IDS = setOf("kernel", "story")
    }
}

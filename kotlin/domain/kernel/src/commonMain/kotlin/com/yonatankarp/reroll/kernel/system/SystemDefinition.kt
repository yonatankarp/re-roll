package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.content.ContentKind
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.version.CaretRange

/** What a rule system is, apart from how it plays: its id, the SDK it was written for, and the names it adds. */
class SystemDefinition(
    val id: PluginId,
    sdk: CaretRange,
    val outcomes: Outcomes,
    contentKinds: Map<String, ContentKind>,
    kinds: List<Kind> = emptyList(),
    settings: List<SystemSetting> = emptyList(),
) {
    val kinds: List<Kind> = kinds.toList()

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
        for (kind in this.kinds) {
            require(kind.name.startsWith("$id:") && LOCAL_NAME.matches(kind.name.removePrefix("$id:"))) {
                "System $id: \"${kind.name}\" must be namespaced as $id:name"
            }
        }
        for ((name, sameName) in this.kinds.groupBy { it.name }) {
            require(sameName.map { it.type }.toSet().size == 1) { "System $id: two classes are named \"$name\"" }
        }
        for ((setting, sameId) in this.settings.groupBy { it.id }) {
            require(sameId.size == 1) { "System $id: two settings are called \"$setting\"" }
        }
    }

    private companion object {
        val RESERVED_IDS = setOf("kernel", "story")
        val LOCAL_NAME = Regex("[A-Za-z][A-Za-z0-9-]*")
    }
}

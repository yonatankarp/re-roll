package com.yonatankarp.reroll.yaml.plugin

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.plugin.PluginManifest

/** What a plugin's `plugin.yaml` says, read from its YAML: a manifest, a world plugin's id, or every flaw in it. */
internal sealed interface ManifestRead {
    /**
     * A rules or adventure plugin's manifest, and the plugins whose entries its `precedence` says win in its runs,
     * highest first, as written, or null when it says nothing of that.
     */
    class Written(val kind: Kind, val manifest: PluginManifest, val precedence: List<PluginId>?) : ManifestRead

    /** A world plugin, which names no rule system and so has no [PluginManifest]: only its [id] is kept. */
    class World(val id: PluginId) : ManifestRead

    /** Never empty, each flaw in the order the manifest's keys are checked. */
    class Refused(val flaws: List<Flaw>) : ManifestRead

    companion object {
        fun of(yaml: Yaml): ManifestRead = ManifestReader().read(yaml)
    }
}

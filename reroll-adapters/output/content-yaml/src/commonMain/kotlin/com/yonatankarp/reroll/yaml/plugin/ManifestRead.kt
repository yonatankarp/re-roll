package com.yonatankarp.reroll.yaml.plugin

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.plugin.PluginManifest

/** What a plugin's `plugin.yaml` says, read from its YAML: a manifest, or every flaw in it. */
internal sealed interface ManifestRead {
    /**
     * A plugin's manifest, a world plugin's naming no rule system, the plugins whose entries its `precedence` says win
     * in its runs, highest first, as written, or null when it says nothing of that (a world plugin never does), and the
     * credit its `attribution` asks to be given, or null when it asks none, and an adventure's `licence`, an SPDX licence
     * expression, or null when it names none.
     */
    class Written(
        val kind: Kind,
        val manifest: PluginManifest,
        val precedence: List<PluginId>?,
        val attribution: String?,
        val licence: String? = null,
    ) : ManifestRead

    /** Never empty, each flaw in the order the manifest's keys are checked. */
    class Refused(val flaws: List<Flaw>) : ManifestRead

    companion object {
        fun of(yaml: Yaml): ManifestRead = ManifestReader().read(yaml)
    }
}

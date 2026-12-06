package com.yonatankarp.reroll.yaml.plugin

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.plugin.PluginManifest
import com.yonatankarp.reroll.kernel.plugin.SystemRequirement
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

private val SHARED_KEYS = listOf("id", "version", "sdk", "requires", "distribution", "edition", "attribution", "kind")
private val SYSTEM_KEYS = SHARED_KEYS + listOf("system", "precedence")
private val REQUIREMENT_KEYS = listOf("plugin", "version")
private val DISTRIBUTIONS = listOf("shipped", "private")

/**
 * Reads one manifest, keeping every flaw. The kind is read first, since it says which keys a manifest may have;
 * then each key in a fixed order, then the keys no manifest has. `distribution`, `edition`, `attribution` and
 * `precedence` are checked and not kept: nothing reads them yet.
 */
internal class ManifestReader {
    private val flaws = mutableListOf<Flaw>()

    fun read(yaml: Yaml): ManifestRead {
        val map = yaml.mapping()
            ?: return ManifestRead.Refused(listOf(Flaw("", Problem.WrongShape(Shape.Map, yaml.shape))))
        val kind = map["kind"]?.text()?.let { word -> Kind.entries.firstOrNull { it.word == word } }
            ?: return ManifestRead.Refused(listOf(Flaw("kind", Problem.NoSuchKind)))
        val id = parsed("id", map["id"], PluginId::parse, Problem.NotPluginId)
        val version = parsed("version", map["version"], Version::parse, Problem.NotVersion)
        val sdk = parsed("sdk", map["sdk"], CaretRange::parse, Problem.NotCaretRange)
        val requires = requirements(map["requires"])
        if (map["distribution"]?.text() !in DISTRIBUTIONS) flaws += Flaw("distribution", Problem.NotDistribution)
        map["edition"]?.let { text("edition", it) }
        map["attribution"]?.let { text("attribution", it) }
        return when (kind) {
            Kind.World -> {
                unknownKeys("", map, SHARED_KEYS)
                if (id == null || version == null || sdk == null || flaws.isNotEmpty()) refused()
                else ManifestRead.World(id)
            }
            Kind.Rules, Kind.Adventure -> {
                val system = parsed("system", map["system"], SystemRequirement::parse, Problem.NotSystemRequirement)
                map["precedence"]?.let(::precedence)
                unknownKeys("", map, SYSTEM_KEYS)
                if (id == null || version == null || sdk == null || system == null) refused()
                else if (flaws.isNotEmpty()) refused()
                else ManifestRead.Written(kind, PluginManifest(id, version, sdk, system, requires))
            }
        }
    }

    private fun precedence(value: Yaml) {
        list("precedence", value)?.forEachIndexed { place, plugin ->
            parsed("precedence.$place", plugin, PluginId::parse, Problem.NotPluginId)
        }
    }

    private fun refused() = ManifestRead.Refused(flaws.toList())

    // Absent is no requirement at all. A requirement that cannot be read is left out, and is a flaw.
    private fun requirements(value: Yaml?): List<PluginManifest.Requirement> {
        val items = value?.let { list("requires", it) }.orEmpty()
        return items.mapIndexedNotNull { place, item -> requirement("requires.$place", item) }
    }

    private fun requirement(at: String, value: Yaml): PluginManifest.Requirement? {
        val map = value.mapping() ?: return null.also { flaws += Flaw(at, Problem.WrongShape(Shape.Map, value.shape)) }
        val plugin = parsed("$at.plugin", map["plugin"], PluginId::parse, Problem.NotPluginId)
        val range = parsed("$at.version", map["version"], CaretRange::parse, Problem.NotCaretRange)
        unknownKeys(at, map, REQUIREMENT_KEYS)
        return if (plugin == null || range == null) null else PluginManifest.Requirement(plugin, range)
    }

    private fun <T> parsed(at: String, value: Yaml?, parse: (String) -> T?, problem: Problem): T? {
        val text = text(at, value) ?: return null
        return parse(text) ?: null.also { flaws += Flaw(at, problem) }
    }

    private fun text(at: String, value: Yaml?): String? {
        val shape = value?.shape ?: Shape.Absent
        return value?.text() ?: null.also { flaws += Flaw(at, Problem.WrongShape(Shape.Text, shape)) }
    }

    private fun list(at: String, value: Yaml): List<Yaml>? =
        value.sequence() ?: null.also { flaws += Flaw(at, Problem.WrongShape(Shape.List, value.shape)) }

    private fun unknownKeys(at: String, map: Yaml.Mapping, known: List<String>) {
        val unknown = map.entries.map { it.first }.filter { it !in known }
        if (unknown.isNotEmpty()) flaws += Flaw(at, Problem.UnknownKeys(unknown))
    }
}

private fun Yaml.mapping(): Yaml.Mapping? = when (this) {
    is Yaml.Mapping -> this
    is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
}

private fun Yaml.sequence(): List<Yaml>? = when (this) {
    is Yaml.Sequence -> items
    is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
}

private fun Yaml.text(): String? = when (this) {
    is Yaml.Text -> text
    is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
}

package com.yonatankarp.reroll.yaml.plugin

import com.yonatankarp.reroll.kernel.plugin.Distribution
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.plugin.PluginManifest
import com.yonatankarp.reroll.kernel.plugin.SystemRequirement
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

private val SHARED_KEYS = listOf("id", "version", "sdk", "requires", "distribution", "edition", "attribution", "kind")
private val SYSTEM_KEYS = SHARED_KEYS + listOf("system", "precedence")
private val ADVENTURE_KEYS = SYSTEM_KEYS + "licence"
private val REQUIREMENT_KEYS = listOf("plugin", "version")
private val DISTRIBUTIONS = Distribution.entries.map { it.word }

/**
 * Reads one manifest, keeping every flaw. The kind is read first, since it says which keys a manifest may have;
 * then each key in a fixed order, then the keys no manifest has. `distribution` is kept. `edition` is checked and not
 * kept: nothing reads it yet. `attribution`, the credit a plugin asks for, is kept, for About, and null when it is not
 * written; a blank one is a flaw. An adventure's `licence`, an SPDX licence expression, is kept trimmed, for About, and
 * null when it is not written. `precedence` is kept as written, in order and with any plugin named twice, and null when
 * it is not written.
 */
internal class ManifestReader {
    private val flaws = mutableListOf<Flaw>()

    fun read(yaml: Yaml): ManifestRead {
        val map = yaml.mapping()
            ?: return ManifestRead.Refused(listOf(Flaw("", Problem.WrongShape(Shape.Map, yaml.shape))))
        val kind = map["kind"]?.text()?.let { word -> Kind.entries.firstOrNull { it.word == word } }
            ?: return ManifestRead.Refused(listOf(Flaw("kind", Problem.NoSuchKind(Kind.entries.map { it.word }))))
        val id = parsed("id", map["id"], PluginId::parse, Problem.NotPluginId)
        val version = parsed("version", map["version"], Version::parse, Problem.NotVersion)
        val sdk = parsed("sdk", map["sdk"], CaretRange::parse, Problem.NotCaretRange)
        val requires = requirements(map["requires"])
        val distribution = Distribution.entries.firstOrNull { it.word == map["distribution"]?.text() }
        if (distribution == null) {
            flaws += Flaw("distribution", Problem.NotOneOf(DISTRIBUTIONS))
        }
        map["edition"]?.let { text("edition", it) }
        val attribution = map["attribution"]?.let(::attribution)
        return when (kind) {
            Kind.World -> {
                unknownKeys("", map, SHARED_KEYS)
                if (id == null || version == null || sdk == null || distribution == null || flaws.isNotEmpty()) refused()
                else ManifestRead.Written(kind, PluginManifest(id, version, sdk, null, requires, distribution), null, attribution)
            }
            Kind.Rules, Kind.Adventure -> {
                val system = parsed("system", map["system"], SystemRequirement::parse, Problem.NotSystemRequirement)
                val precedence = map["precedence"]?.let(::precedence)
                val licence = if (kind == Kind.Adventure) map["licence"]?.let { licence(it) } else null
                unknownKeys("", map, if (kind == Kind.Adventure) ADVENTURE_KEYS else SYSTEM_KEYS)
                if (id == null || version == null || sdk == null || system == null) refused()
                else if (distribution == null || flaws.isNotEmpty()) refused()
                else {
                    val manifest = PluginManifest(id, version, sdk, system, requires, distribution)
                    ManifestRead.Written(kind, manifest, precedence, attribution, licence)
                }
            }
        }
    }

    // Only read where it holds no flaw, so every plugin it names is kept.
    private fun precedence(value: Yaml): List<PluginId> =
        list("precedence", value)?.mapIndexedNotNull { place, plugin ->
            parsed("precedence.$place", plugin, PluginId::parse, Problem.NotPluginId)
        }.orEmpty()

    // Kept trimmed, as About prints it.
    private fun licence(value: Yaml): String? =
        parsed("licence", value, { it.trim().takeIf(::isSpdxExpression) }, Problem.NotSpdxExpression)

    // A credit of nothing but spaces would give About an empty line.
    private fun attribution(value: Yaml): String? =
        parsed("attribution", value, { it.takeIf(String::isNotBlank) }, Problem.Blank)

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

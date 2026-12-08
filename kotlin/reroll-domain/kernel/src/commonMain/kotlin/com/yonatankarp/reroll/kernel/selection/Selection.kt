package com.yonatankarp.reroll.kernel.selection

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.plugin.PluginManifest
import com.yonatankarp.reroll.kernel.system.SDK_VERSION
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

/** What comes of choosing the plugins of a run: the plugins and their rule system, or everything in the way. */
sealed interface Selection {
    /**
     * The plugins that load, in the order they load in: each one after every plugin it requires that is installed.
     * A refused run's too, so whoever tells of it can tell what else is wrong with the plugins it would have read.
     */
    val order: List<PluginManifest>

    class Selected internal constructor(override val order: List<PluginManifest>, val system: SystemDefinition) :
        Selection

    /** [findings] is never empty. */
    class Refused internal constructor(override val order: List<PluginManifest>, val findings: List<Finding>) :
        Selection

    /** One thing that keeps a run from being played with the plugins asked for. [plugin] is whose problem it is. */
    sealed interface Finding {
        /** [plugin] needs [missing], which is not installed. A plugin asked for by the player needs itself. */
        data class Missing(val plugin: PluginId, val missing: PluginId) : Finding

        /** [plugin] is needed, through [through], by a plugin it needs itself. */
        data class Cycle(val plugin: PluginId, val through: PluginId) : Finding

        /** [plugin] needs [required] in a version of [range], and the one installed is [found]. */
        data class RequirementNotMet(
            val plugin: PluginId,
            val required: PluginId,
            val range: CaretRange,
            val found: Version,
        ) : Finding

        /** [plugin] is part of the run and installed once more than the one copy that loads, the first. */
        data class InstalledTwice(val plugin: PluginId) : Finding

        /** [plugin] was written for an SDK of [range], which this one is not. */
        data class SdkNotMet(val plugin: PluginId, val range: CaretRange) : Finding

        /** The run's plugins name more than one rule system. [plugin] loads first, and [systems] are in order of id. */
        @ConsistentCopyVisibility
        data class SeveralSystems internal constructor(val plugin: PluginId, val systems: List<PluginId>) : Finding

        /** [plugin] was written for [system], which is not installed. */
        data class UnknownSystem(val plugin: PluginId, val system: PluginId) : Finding

        /** [plugin] needs [system] in a version of [range], and the one installed is [found]. */
        data class SystemNotMet(
            val plugin: PluginId,
            val system: PluginId,
            val range: CaretRange,
            val found: Version,
        ) : Finding
    }

    companion object {
        /**
         * The plugins a run of [requested] loads, out of those [installed], and the one of [systems] they all name.
         * [installed] is in the order the plugins were met on disk: of two with one id the first is the one that
         * loads, and each later one is a finding when the run needs that plugin.
         */
        fun of(installed: List<PluginManifest>, requested: PluginId, systems: List<SystemDefinition>): Selection {
            val byId = installed.groupBy { it.id }.mapValues { (_, same) -> same.first() }
            val findings = mutableListOf<Finding>()
            val order = loadOrder(byId, requested, findings)
            val met = mutableSetOf<PluginId>()
            for (plugin in installed) {
                if (!met.add(plugin.id) && order.any { it.id == plugin.id }) findings += Finding.InstalledTwice(plugin.id)
            }
            for (plugin in order) {
                if (!plugin.sdk.accepts(SDK_VERSION)) findings += Finding.SdkNotMet(plugin.id, plugin.sdk)
            }
            val system = systemOf(order, systems, findings) ?: return Refused(order.toList(), findings.toList())
            return if (findings.isEmpty()) Selected(order.toList(), system) else Refused(order.toList(), findings.toList())
        }
    }
}

/** [requested] and all it requires, each after what it requires, a plugin's requirements in order of their ids. */
private fun loadOrder(
    installed: Map<PluginId, PluginManifest>,
    requested: PluginId,
    findings: MutableList<Selection.Finding>,
): List<PluginManifest> {
    val order = mutableListOf<PluginManifest>()
    val entered = mutableSetOf<PluginId>()

    fun visit(id: PluginId, from: PluginId) {
        if (order.any { it.id == id }) return
        if (id in entered) {
            findings += Selection.Finding.Cycle(id, from)
            return
        }
        val plugin = installed[id]
        if (plugin == null) {
            findings += Selection.Finding.Missing(from, id)
            return
        }
        entered += id
        // A stable sort, so a plugin required twice keeps the order its ranges were written in.
        for (requirement in plugin.requires.sortedBy { it.plugin.value }) {
            val found = installed[requirement.plugin]?.version
            if (found != null && !requirement.range.accepts(found)) {
                findings += Selection.Finding.RequirementNotMet(id, requirement.plugin, requirement.range, found)
            }
            visit(requirement.plugin, id)
        }
        order += plugin
    }

    visit(requested, requested)
    return order
}

/** The one of [systems] every plugin of [order] names, or null with the reason among [findings]. */
private fun systemOf(
    order: List<PluginManifest>,
    systems: List<SystemDefinition>,
    findings: MutableList<Selection.Finding>,
): SystemDefinition? {
    val first = order.firstOrNull() ?: return null
    val named = order.map { it.system.system }.distinct()
    if (named.size > 1) {
        findings += Selection.Finding.SeveralSystems(first.id, named.sortedBy { it.value })
        return null
    }
    val system = systems.find { it.id == first.system.system }
    for (plugin in order) {
        if (system == null) {
            findings += Selection.Finding.UnknownSystem(plugin.id, plugin.system.system)
        } else if (!plugin.system.range.accepts(system.version)) {
            findings +=
                Selection.Finding.SystemNotMet(plugin.id, system.id, plugin.system.range, system.version)
        }
    }
    return system
}

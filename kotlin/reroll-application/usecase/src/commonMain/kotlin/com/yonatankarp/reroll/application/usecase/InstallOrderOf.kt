package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.IndexedPackage
import com.yonatankarp.reroll.kernel.plugin.PluginId

/**
 * The order [wanted] is installed in, from the [stores]' lists in the order they were added, in a game holding the
 * plugins [present]: each plugin a package's plugins require that neither the game nor the package itself has comes
 * from the first package holding it, looked for in the package's own store first, then in the others; each package
 * that gives one is installed before the one that needs it, each once, a package already on the way (as in a cycle)
 * not visited again.
 */
internal fun installOrderOf(
    wanted: InstallStep,
    stores: Map<StoreRepo, List<IndexedPackage>>,
    present: Set<PluginId>,
): InstallOrder {
    val order = mutableListOf<InstallStep>()
    val have = present.toMutableSet()
    val visited = mutableSetOf<Pair<StoreRepo, PackageId>>()

    fun providerOf(plugin: PluginId, repo: StoreRepo): InstallStep? =
        (listOf(repo) + stores.keys.filter { it != repo }).firstNotNullOfOrNull { from ->
            stores[from].orEmpty().firstOrNull { pkg -> pkg.plugins.any { it.id == plugin } }?.let { InstallStep(from, it) }
        }

    fun visit(step: InstallStep): InstallOrder.Missing? {
        if (!visited.add(step.repo to step.pkg.id)) return null
        val own = step.pkg.plugins.map { it.id }.toSet()
        for (needed in step.pkg.plugins.flatMap { it.requires }) {
            if (needed in have || needed in own) continue
            val provider = providerOf(needed, step.repo) ?: return InstallOrder.Missing(step.pkg.title, needed)
            visit(provider)?.let { return it }
        }
        have += own
        order += step
        return null
    }

    return visit(wanted) ?: InstallOrder.Steps(order)
}

package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.store.PackageStatus
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.IndexedPackage
import com.yonatankarp.reroll.application.port.output.InstalledFrom
import com.yonatankarp.reroll.kernel.plugin.PluginId

/**
 * Whether [pkg], as the store [repo] lists it, is in a game holding the plugins [present], where [record] is what was
 * kept of installing it, if anything. Installed from this store and its plugins all still here (or it holds none, as a
 * library or art pack does): installed while the zip is the one the store lists, else an update. Otherwise installed
 * only where it holds plugins and every one is here, brought by a zip, another store or the game itself; else to
 * install. The zip's SHA-256 marks its version, a store listing none of its own.
 */
internal fun statusOf(repo: StoreRepo, pkg: IndexedPackage, record: InstalledFrom?, present: Set<PluginId>): PackageStatus {
    val plugins = pkg.plugins.map { it.id }
    val here = plugins.all { it in present }
    return when {
        record != null && record.repo == repo && here ->
            if (record.sha256 == pkg.sha256) PackageStatus.Installed else PackageStatus.Update
        plugins.isNotEmpty() && here -> PackageStatus.Installed
        else -> PackageStatus.Install
    }
}

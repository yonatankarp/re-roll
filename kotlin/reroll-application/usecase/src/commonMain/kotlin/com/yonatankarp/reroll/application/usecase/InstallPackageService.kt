package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.content.ZipInstalled
import com.yonatankarp.reroll.application.port.input.store.InstallPackage
import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.PackageInstalled
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.ContentInstaller
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.Downloaded
import com.yonatankarp.reroll.application.port.output.StoreIndex
import com.yonatankarp.reroll.application.port.output.StoreInstalls
import com.yonatankarp.reroll.application.port.output.StoreList
import com.yonatankarp.reroll.application.port.output.StoreShelves
import com.yonatankarp.reroll.application.port.output.StoreTokens

/**
 * [InstallPackage]: every store [list] keeps read from [shelves] with its token from [tokens], the order worked out
 * against the plugins [content] holds, and each package in turn downloaded, installed by [installer] as a picked zip
 * is, and kept in [installs] as installed from its store. A plugin no store holds refuses it all before anything is
 * downloaded; a package that fails stops the rest, those before it staying installed. Once anything went in,
 * [content] lets go of what it read, so the new adventures are read afresh.
 */
class InstallPackageService(
    private val list: StoreList,
    private val tokens: StoreTokens,
    private val shelves: StoreShelves,
    private val installs: StoreInstalls,
    private val installer: ContentInstaller,
    private val content: ContentSource,
) : InstallPackage {
    override operator fun invoke(repo: StoreRepo, pkg: PackageId): PackageInstalled {
        val stores = list.repos().associateWith { store ->
            when (val index = shelves.index(store, tokens.token(store))) {
                is StoreIndex.Read -> index.packages
                is StoreIndex.Unread -> emptyList()
            }
        }
        val wanted = stores[repo].orEmpty().firstOrNull { it.id == pkg }
            ?: return PackageInstalled.Refused(emptyList(), "That package isn't in $repo any more.")
        val steps = when (val order = installOrderOf(InstallStep(repo, wanted), stores, content.plugins())) {
            is InstallOrder.Steps -> order.steps
            is InstallOrder.Missing ->
                return PackageInstalled.Refused(emptyList(), "${order.title} needs ${order.plugin}, which none of your stores has.")
        }
        val done = mutableListOf<String>()
        try {
            for (step in steps) {
                val failed = done.installed(step) ?: continue
                return PackageInstalled.Refused(done.toList(), failed)
            }
            return PackageInstalled.Installed(done.toList())
        } finally {
            if (done.isNotEmpty()) content.forget()
        }
    }

    // The step's package downloaded, installed and kept, its title added to [done]; or why not.
    private fun MutableList<String>.installed(step: InstallStep): String? {
        val zip = when (val downloaded = shelves.download(step.repo, tokens.token(step.repo), step.pkg)) {
            is Downloaded.Zip -> downloaded.bytes
            is Downloaded.Failed -> return downloaded.said
        }
        return when (val installed = installer.install(zip)) {
            is ZipInstalled.Installed -> {
                installs.keep(step.pkg.id, step.repo, step.pkg.sha256)
                add(step.pkg.title)
                null
            }
            is ZipInstalled.Refused -> installed.said
            ZipInstalled.NonePicked -> "${step.pkg.title}'s zip held nothing to install."
        }
    }
}

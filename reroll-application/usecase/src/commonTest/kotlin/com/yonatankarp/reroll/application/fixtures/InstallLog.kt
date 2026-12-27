package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.InstalledFrom
import com.yonatankarp.reroll.application.port.output.StoreInstalls

/** What was installed from the stores, held in memory, starting with [kept]. */
internal class InstallLog(kept: Map<PackageId, InstalledFrom> = emptyMap()) : StoreInstalls {
    var kept: Map<PackageId, InstalledFrom> = kept
        private set

    override fun installed(): Map<PackageId, InstalledFrom> = kept

    override fun keep(pkg: PackageId, repo: StoreRepo, sha256: String) {
        kept = kept + (pkg to InstalledFrom(repo, sha256))
    }
}

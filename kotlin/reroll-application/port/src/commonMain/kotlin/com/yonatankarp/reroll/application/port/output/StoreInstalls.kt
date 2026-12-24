package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.StoreRepo

/** Which packages were installed from a store, and from which, kept between games. */
interface StoreInstalls {
    /** Each package installed from a store: where it came from and the zip installed. */
    fun installed(): Map<PackageId, InstalledFrom>

    /** Keeps [pkg] as installed from [repo], the zip whose SHA-256 is [sha256], in place of any it was before. */
    fun keep(pkg: PackageId, repo: StoreRepo, sha256: String)
}

package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.store.StoreRepo

/** Where a store's list of packages, and each package's zip, are read from: its repository's "store" release. */
interface StoreShelves {
    /** What [repo] lists, read with [token] where one is kept, or why it could not be read; never thrown. */
    fun index(repo: StoreRepo, token: String?): StoreIndex

    /**
     * The zip of [pkg] from [repo], read with [token] where one is kept, given only once it is the size and SHA-256 the
     * store lists; or why it could not be downloaded; never thrown.
     */
    fun download(repo: StoreRepo, token: String?, pkg: IndexedPackage): Downloaded
}

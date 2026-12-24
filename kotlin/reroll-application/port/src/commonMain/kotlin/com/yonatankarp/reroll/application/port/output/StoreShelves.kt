package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.store.StoreOffer
import com.yonatankarp.reroll.application.port.input.store.StoreRepo

/** Where a store's list of packages is read from: its repository's "store" release. */
interface StoreShelves {
    /** What [repo] offers, read with [token] where one is kept, or why it could not be read; never thrown. */
    fun offer(repo: StoreRepo, token: String?): StoreOffer
}

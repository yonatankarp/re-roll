package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.store.RemoveStore
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.StoreList
import com.yonatankarp.reroll.application.port.output.StoreTokens

/** [RemoveStore]: the store's token forgotten by [tokens] first, then the store taken from [list]. */
class RemoveStoreService(private val list: StoreList, private val tokens: StoreTokens) : RemoveStore {
    override operator fun invoke(repo: StoreRepo) {
        tokens.forget(repo)
        list.keep(list.repos() - repo)
    }
}

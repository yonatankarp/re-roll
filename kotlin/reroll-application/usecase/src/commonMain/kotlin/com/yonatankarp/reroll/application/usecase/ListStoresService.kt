package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.store.ListStores
import com.yonatankarp.reroll.application.port.input.store.ListedStore
import com.yonatankarp.reroll.application.port.output.StoreList
import com.yonatankarp.reroll.application.port.output.StoreShelves
import com.yonatankarp.reroll.application.port.output.StoreTokens

/** [ListStores]: the stores [list] keeps, each read from [shelves] with the token [tokens] keeps for it. */
class ListStoresService(
    private val list: StoreList,
    private val tokens: StoreTokens,
    private val shelves: StoreShelves,
) : ListStores {
    override operator fun invoke(): List<ListedStore> =
        list.repos().map { repo -> ListedStore(repo, tokens.kept(repo), shelves.offer(repo, tokens.token(repo))) }
}

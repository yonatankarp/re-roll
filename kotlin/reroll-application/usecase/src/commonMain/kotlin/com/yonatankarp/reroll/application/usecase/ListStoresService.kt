package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.store.ListStores
import com.yonatankarp.reroll.application.port.input.store.ListedStore
import com.yonatankarp.reroll.application.port.input.store.OfferedPackage
import com.yonatankarp.reroll.application.port.input.store.StoreOffer
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.StoreIndex
import com.yonatankarp.reroll.application.port.output.StoreInstalls
import com.yonatankarp.reroll.application.port.output.StoreList
import com.yonatankarp.reroll.application.port.output.StoreShelves
import com.yonatankarp.reroll.application.port.output.StoreTokens

/**
 * [ListStores]: the stores [list] keeps, each read from [shelves] with the token [tokens] keeps for it, each package
 * told whether it is in the game: by what [installs] kept of installing it and the plugins [content] holds, both read
 * once for the whole list.
 */
class ListStoresService(
    private val list: StoreList,
    private val tokens: StoreTokens,
    private val shelves: StoreShelves,
    private val installs: StoreInstalls,
    private val content: ContentSource,
) : ListStores {
    override operator fun invoke(): List<ListedStore> {
        val present = content.plugins()
        val installed = installs.installed()
        return list.repos().map { repo ->
            val offer = when (val index = shelves.index(repo, tokens.token(repo))) {
                is StoreIndex.Read -> StoreOffer.Read(
                    index.packages.map { pkg ->
                        OfferedPackage(pkg.id, pkg.title, pkg.kinds, pkg.size, statusOf(repo, pkg, installed[pkg.id], present))
                    },
                )
                is StoreIndex.Unread -> StoreOffer.Unread(index.said, index.tokenRefused)
            }
            ListedStore(repo, tokens.kept(repo), offer)
        }
    }
}

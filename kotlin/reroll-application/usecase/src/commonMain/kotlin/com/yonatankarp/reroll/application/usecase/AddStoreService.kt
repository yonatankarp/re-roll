package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.store.AddStore
import com.yonatankarp.reroll.application.port.input.store.StoreAdded
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.StoreList
import com.yonatankarp.reroll.application.port.output.StoreTokens

/**
 * [AddStore]: the store added at the end of [list], where it is not there already, and the token written, spaces
 * around it passed over, kept by [tokens]; a token is at most 255 characters, none of them a space or beyond ASCII.
 * Nothing changes where either cannot be read.
 */
class AddStoreService(private val list: StoreList, private val tokens: StoreTokens) : AddStore {
    override operator fun invoke(repo: String, token: String): StoreAdded {
        val store = StoreRepo.parse(repo) ?: return StoreAdded.NotARepo
        val written = token.trim()
        if (written.isNotEmpty() && !isAToken(written)) return StoreAdded.NotAToken
        val kept = if (written.isEmpty()) tokens.kept(store) else tokens.keep(store, written)
        val repos = list.repos()
        if (store !in repos) list.keep(repos + store)
        return StoreAdded.Added(store, kept)
    }

    private fun isAToken(token: String): Boolean = token.length <= LONGEST && token.all { it in '!'..'~' }
}

/** The longest token kept. */
private const val LONGEST = 255

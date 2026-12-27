package com.yonatankarp.reroll.application.port.input.store

/** What came of adding a store. */
sealed interface StoreAdded {
    /** What was written names no GitHub repository, so nothing changed. */
    data object NotARepo : StoreAdded

    /** The token written cannot be a GitHub token, so nothing changed. */
    data object NotAToken : StoreAdded

    /** The store [repo] is among the player's, its token kept as [token] says. */
    data class Added(val repo: StoreRepo, val token: TokenKept) : StoreAdded
}
